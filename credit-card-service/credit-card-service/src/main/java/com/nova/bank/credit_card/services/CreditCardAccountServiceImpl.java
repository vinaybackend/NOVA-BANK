package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.dto.request.*;
import com.nova.bank.credit_card.dto.response.*;
import com.nova.bank.credit_card.clients.AccountClient;
import com.nova.bank.credit_card.clients.CustomerClient;
import com.nova.bank.credit_card.clients.CustomerProfileResponse;
import com.nova.bank.credit_card.clients.AccountCardPaymentRequest;
import com.nova.bank.credit_card.entities.*;
import com.nova.bank.credit_card.enums.*;
import com.nova.bank.credit_card.repositories.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import feign.FeignException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Objects;

@Service
public class CreditCardAccountServiceImpl implements CreditCardAccountService {
    private final CreditCardApplicationRepository applications;
    private final CreditCardTransactionRepository transactions;
    private final CreditCardStatementRepository statements;
    private final CreditCardDisputeRepository disputes;
    private final CreditCardAuditRepository audits;
    private final CreditCardRepaymentPlanRepository repaymentPlans;
    private final CustomerClient customerClient;
    private final AccountClient accountClient;
    private final CreditCardCashAdvanceSigner cashAdvanceSigner;
    private final CreditCardPinService pinService;
    private final CardNumberService cardNumberService;
    private final TransactionTemplate transactionTemplate;
    private final BigDecimal cashAdvanceFeeRate;
    private final BigDecimal cashAdvanceMinimumFee;

    public CreditCardAccountServiceImpl(CreditCardApplicationRepository applications, CreditCardTransactionRepository transactions,
                                        CreditCardStatementRepository statements, CreditCardDisputeRepository disputes,
                                        CreditCardAuditRepository audits,
                                        CreditCardRepaymentPlanRepository repaymentPlans,
                                        CustomerClient customerClient,
                                        AccountClient accountClient, CreditCardCashAdvanceSigner cashAdvanceSigner,
                                        CreditCardPinService pinService, CardNumberService cardNumberService,
                                        PlatformTransactionManager transactionManager,
                                        @Value("${nova.credit-card.cash-advance.fee-rate:0.01}") BigDecimal cashAdvanceFeeRate,
                                        @Value("${nova.credit-card.cash-advance.minimum-fee:0.00}") BigDecimal cashAdvanceMinimumFee) {
        this.applications=applications; this.transactions=transactions; this.statements=statements; this.disputes=disputes;
        this.audits=audits;
        this.repaymentPlans=repaymentPlans;
        this.customerClient=customerClient;
        this.accountClient=accountClient;
        this.cashAdvanceSigner=cashAdvanceSigner;
        this.pinService=pinService;
        this.cardNumberService=cardNumberService;
        this.transactionTemplate=new TransactionTemplate(transactionManager);
        this.cashAdvanceFeeRate=cashAdvanceFeeRate;
        this.cashAdvanceMinimumFee=cashAdvanceMinimumFee;
        if (cashAdvanceFeeRate.signum() < 0 || cashAdvanceMinimumFee.signum() < 0) {
            throw new IllegalArgumentException("Cash-advance fee configuration cannot be negative");
        }
    }

    private CreditCardApplication owned(Long id, String customer) {
        CreditCardApplication a=applications.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Credit card not found"));
        if (!a.getCustomerIdentifier().equals(currentCustomerId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"This card belongs to another customer");
        return a;
    }

    private CreditCardApplication activeCard(Long id, String customer) {
        CreditCardApplication application=applications.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Credit card not found"));
        if (!application.getCustomerIdentifier().equals(currentCustomerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"This card belongs to another customer");
        }
        if (!application.isCardActive() || application.getStatus()!=CreditCardApplicationStatus.ACTIVE)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Card is not active");
        return application;
    }

    private String currentCustomerId() {
        CustomerProfileResponse profile=customerClient.getCurrentProfile();
        if (profile == null || profile.customerId() == null || profile.customerId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"A verified customer profile is required");
        }
        return profile.customerId();
    }

    private void verifyPin(Long applicationId, String pin) {
        CreditCardPinService.PinResult result = pinService.verify(applicationId, currentCustomerId(), pin);
        if (result == CreditCardPinService.PinResult.NOT_CONFIGURED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Set a card PIN before using available credit");
        }
        if (result == CreditCardPinService.PinResult.INVALID) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Card PIN is incorrect");
        }
        if (result == CreditCardPinService.PinResult.LOCKED) {
            throw new ResponseStatusException(HttpStatus.LOCKED, "Card PIN is locked for 15 minutes after repeated failed attempts");
        }
    }

    @Transactional
    public CreditCardTransactionResponse purchase(Long applicationId, CreditCardPurchaseRequest request, String customer) {
        verifyPin(applicationId, request.pin());
        CreditCardApplication a=activeCard(applicationId,customer);
        if (request.amount()==null || request.amount().compareTo(BigDecimal.ZERO)<=0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Purchase amount must be greater than zero");

        if (request.emiMonths()!=null && request.emiMonths()!=0 && (request.emiMonths()<3 || request.emiMonths()>60))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"EMI tenure must be 0 or between 3 and 60 months");

        if (a.getAvailableCredit()==null || a.getAvailableCredit().compareTo(request.amount())<0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Purchase exceeds available credit");

        CreditCardTransaction t=new CreditCardTransaction()
                .setApplication(a)
                .setTransactionType(CreditCardTransactionType.PURCHASE)
                .setStatus(CreditCardTransactionStatus.COMPLETED)
                .setAmount(request.amount())
                .setMerchantName(request.merchantName())
                .setMerchantCategory(request.merchantCategory())
                .setEmiMonths(request.emiMonths())
                .setRewardPoints((int)(request.amount().longValue()/100));
        transactions.save(t);
        a.setOutstandingAmount(a.getOutstandingAmount().add(request.amount()));
        a.setAvailableCredit(a.getCreditLimit().subtract(a.getOutstandingAmount()));
        applications.save(a);
        audit(a, "PURCHASE_POSTED", customer, "Simulated purchase posted: " + request.amount());
        return transactionResponse(t);
    }

    public void setPin(Long applicationId, CreditCardPinRequest request, String customer) {
        CreditCardPinService.PinResult result = pinService.setPin(
                applicationId, currentCustomerId(), request.currentPin(), request.newPin());
        if (result == CreditCardPinService.PinResult.LOCKED) {
            throw new ResponseStatusException(HttpStatus.LOCKED, "Card PIN is locked for 15 minutes after repeated failed attempts");
        }
        if (result == CreditCardPinService.PinResult.INVALID) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Current card PIN is incorrect");
        }
        if (result == CreditCardPinService.PinResult.CARD_NOT_ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Activate the card before setting its PIN");
        }
    }

    public CreditCardTransactionResponse cashAdvance(Long applicationId, CreditCardCashAdvanceRequest request) {
        String customerId = currentCustomerId();
        verifyPin(applicationId, request.pin());
        String operationId = "CC-ADV-" + applicationId + "-" + request.operationId();
        AccountCashAdvanceRequest accountRequest = new AccountCashAdvanceRequest(
                operationId, customerId, request.destinationAccountNumber().trim(), request.amount(),
                request.quotedFee());
        String signature = cashAdvanceSigner.sign(accountRequest);
        CreditCardTransaction pending = transactionTemplate.execute(status ->
                prepareCashAdvance(applicationId, customerId, operationId, request));
        if (pending == null) {
            throw new IllegalStateException("Cash-advance preparation returned no result");
        }
        if (pending.getStatus() == CreditCardTransactionStatus.COMPLETED) {
            return transactionResponse(pending);
        }
        if (pending.getStatus() != CreditCardTransactionStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This cash-advance request has already been declined and cannot be reused");
        }

        try {
            accountClient.creditCardCashAdvance(accountRequest, signature);
        } catch (FeignException exception) {
            if (exception.status() >= 400 && exception.status() < 500) {
                transactionTemplate.executeWithoutResult(status ->
                        declineCashAdvance(operationId, customerId));
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "The destination account could not be credited; the cash advance was declined");
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Cash advance is pending confirmation. Retry the same request to safely complete it");
        }

        CreditCardTransaction completed = transactionTemplate.execute(status ->
                completeCashAdvance(operationId, customerId));
        if (completed == null) {
            throw new IllegalStateException("Cash-advance completion returned no result");
        }
        return transactionResponse(completed);
    }

    public CreditCardTransactionResponse transferByCardNumber(CreditCardNumberTransferRequest request) {
        String customerId = currentCustomerId();
        String fingerprint = cardNumberService.fingerprint(request.cardNumber());
        CreditCardApplication application = applications.findByCardNumberFingerprint(fingerprint)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No NOVA credit card matches this card number"));
        if (!application.getCustomerIdentifier().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This card number does not belong to the signed-in customer");
        }
        BigDecimal fee = calculateCashAdvanceFee(request.amount());
        CreditCardCashAdvanceRequest cashAdvanceRequest = new CreditCardCashAdvanceRequest(
                request.operationId(), request.destinationAccountNumber(), request.amount(), fee, request.pin());
        return cashAdvance(application.getId(), cashAdvanceRequest);
    }

    public CreditCardPaymentResponse payByCardNumber(CreditCardPaymentRequest request) {
        String customerId = currentCustomerId();
        String fingerprint = cardNumberService.fingerprint(request.cardNumber());
        CreditCardApplication application = applications.findByCardNumberFingerprint(fingerprint)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No NOVA credit card matches this card number"));
        if (!application.getCustomerIdentifier().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This card number does not belong to the signed-in customer");
        }

        String operationId = "CC-PAY-" + request.operationId();
        CreditCardTransaction pending = transactionTemplate.execute(status ->
                preparePayment(application.getId(), customerId, request, operationId));
        if (pending == null) {
            throw new IllegalStateException("Credit-card payment preparation returned no result");
        }
        if (pending.getStatus() == CreditCardTransactionStatus.COMPLETED) {
            return paymentResponse(pending);
        }
        if (pending.getStatus() != CreditCardTransactionStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This payment request was declined; use a new operation ID");
        }

        try {
            accountClient.debitCreditCardPayment(new AccountCardPaymentRequest(
                    operationId, customerId, request.sourceAccountNumber().trim(), pending.getAmount()));
        } catch (FeignException exception) {
            if (exception.status() >= 400 && exception.status() < 500) {
                transactionTemplate.executeWithoutResult(status -> declinePayment(operationId));
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "The NOVA account could not be debited; the credit-card payment was declined");
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Payment is pending confirmation. Retry the same request to safely complete it");
        }

        CreditCardTransaction completed = transactionTemplate.execute(status -> completePayment(operationId));
        if (completed == null) {
            throw new IllegalStateException("Credit-card payment completion returned no result");
        }
        return paymentResponse(completed);
    }

    private CreditCardTransaction preparePayment(Long applicationId, String customerId,
                                                  CreditCardPaymentRequest request, String operationId) {
        CreditCardApplication application = applications.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card not found"));
        if (!application.getCustomerIdentifier().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This card belongs to another customer");
        }

        CreditCardTransaction existing = transactions.findByTransactionReferenceForUpdate(operationId).orElse(null);
        if (existing != null) {
            boolean sameMode = request.mode() == CreditCardPaymentMode.EMI
                    ? existing.isConvertedToEmi()
                    : !existing.isConvertedToEmi();
            boolean sameTenure = request.mode() != CreditCardPaymentMode.EMI
                    || (existing.getEmiPrincipal() != null
                    ? Objects.equals(existing.getEmiMonths(), request.emiMonths())
                    : request.emiMonths() == null
                    || Objects.equals(existing.getEmiMonths(), request.emiMonths()));
            if (!Objects.equals(existing.getApplication().getId(), applicationId)
                    || existing.getTransactionType() != CreditCardTransactionType.PAYMENT
                    || !sameMode
                    || !sameTenure
                    || !Objects.equals(existing.getSourceAccountFingerprint(),
                    accountFingerprint(request.sourceAccountNumber()))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Operation ID was already used for a different payment");
            }
            if (existing.getStatus() == CreditCardTransactionStatus.DECLINED) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This payment request was declined; use a new operation ID");
            }
            return existing;
        }

        if (transactions.existsByApplicationAndTransactionTypeAndStatus(
                application, CreditCardTransactionType.PAYMENT, CreditCardTransactionStatus.PENDING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A credit-card payment is already pending; retry its operation ID first");
        }

        BigDecimal outstanding = application.getOutstandingAmount() == null
                ? BigDecimal.ZERO : application.getOutstandingAmount();
        if (outstanding.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "There is no outstanding card balance to pay");
        }

        CreditCardRepaymentPlan activePlan = repaymentPlans.findActiveByApplicationForUpdate(application)
                .orElse(null);
        CreditCardTransaction transaction = new CreditCardTransaction()
                .setApplication(application)
                .setTransactionReference(operationId)
                .setTransactionType(CreditCardTransactionType.PAYMENT)
                .setStatus(CreditCardTransactionStatus.PENDING)
                .setMerchantName("NOVA CREDIT CARD REPAYMENT")
                .setSourceAccountFingerprint(accountFingerprint(request.sourceAccountNumber()));

        if (request.mode() == CreditCardPaymentMode.FULL) {
            if (request.emiMonths() != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "EMI tenure must only be supplied for an EMI payment");
            }
            transaction.setAmount(outstanding);
            if (activePlan != null) {
                transaction.setRepaymentPlanId(activePlan.getId());
            }
        } else if (activePlan != null) {
            if (request.emiMonths() != null && request.emiMonths() != activePlan.getTenureMonths()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "An active EMI plan already exists with a different tenure");
            }
            transaction.setAmount(nextInstallment(activePlan))
                    .setEmiMonths(activePlan.getTenureMonths())
                    .setRepaymentPlanId(activePlan.getId())
                    .setConvertedToEmi(true);
        } else {
            Integer months = request.emiMonths();
            if (months == null || months < 3 || months > 60) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "EMI tenure must be between 3 and 60 months");
            }
            BigDecimal annualRate = application.getCreditCardProduct().getAnnualInterestRate();
            if (annualRate == null || annualRate.signum() < 0 || annualRate.compareTo(new BigDecimal("100")) > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "A valid branch-manager-approved interest rate is required for EMI");
            }
            transaction.setAmount(CreditCardRepaymentCalculator.monthlyInstallment(outstanding, annualRate, months))
                    .setEmiMonths(months)
                    .setEmiInterestRate(annualRate)
                    .setEmiPrincipal(outstanding)
                    .setConvertedToEmi(true);
        }

        return transactions.save(transaction);
    }

    private CreditCardTransaction completePayment(String operationId) {
        CreditCardTransaction transaction = transactions.findByTransactionReferenceForUpdate(operationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit-card payment not found"));
        if (transaction.getStatus() == CreditCardTransactionStatus.COMPLETED) {
            return transaction;
        }
        if (transaction.getStatus() != CreditCardTransactionStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Credit-card payment is not pending");
        }

        CreditCardApplication application = applications.findByIdForUpdate(transaction.getApplication().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card not found"));
        BigDecimal outstanding = application.getOutstandingAmount() == null
                ? BigDecimal.ZERO : application.getOutstandingAmount();
        CreditCardRepaymentPlan plan = null;

        if (transaction.isConvertedToEmi() && transaction.getEmiPrincipal() != null) {
            BigDecimal totalPayable = CreditCardRepaymentCalculator.totalPayable(
                    transaction.getEmiPrincipal(), transaction.getEmiInterestRate(),
                    transaction.getAmount(), transaction.getEmiMonths());
            BigDecimal interest = totalPayable.subtract(transaction.getEmiPrincipal()).max(BigDecimal.ZERO);
            outstanding = outstanding.add(interest);
            plan = new CreditCardRepaymentPlan()
                    .setApplication(application)
                    .setPrincipal(transaction.getEmiPrincipal())
                    .setAnnualInterestRate(transaction.getEmiInterestRate())
                    .setTenureMonths(transaction.getEmiMonths())
                    .setMonthlyInstallment(transaction.getAmount())
                    .setTotalPayable(totalPayable)
                    .setRemainingAmount(totalPayable)
                    .setInstallmentsPaid(0)
                    .setNextDueDate(LocalDate.now())
                    .setActive(true);
            plan = repaymentPlans.save(plan);
            transaction.setRepaymentPlanId(plan.getId());
        } else if (transaction.getRepaymentPlanId() != null) {
            plan = repaymentPlans.findByIdForUpdate(transaction.getRepaymentPlanId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "The linked EMI plan no longer exists"));
        }

        outstanding = outstanding.subtract(transaction.getAmount()).max(BigDecimal.ZERO);
        application.setOutstandingAmount(outstanding);
        BigDecimal creditLimit = application.getCreditLimit() == null
                ? application.getCreditCardProduct().getMaxCreditLimit() : application.getCreditLimit();
        application.setAvailableCredit(creditLimit.subtract(outstanding));
        applications.save(application);

        if (plan != null) {
            if (transaction.isConvertedToEmi()) {
                int installmentsPaid = plan.getInstallmentsPaid() + 1;
                BigDecimal remaining = plan.getRemainingAmount().subtract(transaction.getAmount()).max(BigDecimal.ZERO);
                boolean active = remaining.signum() > 0 && installmentsPaid < plan.getTenureMonths();
                plan.setInstallmentsPaid(installmentsPaid)
                        .setRemainingAmount(remaining)
                        .setActive(active)
                        .setNextDueDate(active ? LocalDate.now().plusMonths(1) : null);
            } else {
                plan.setRemainingAmount(BigDecimal.ZERO).setActive(false).setNextDueDate(null);
            }
            repaymentPlans.save(plan);
        }

        transaction.setStatus(CreditCardTransactionStatus.COMPLETED);
        CreditCardTransaction saved = transactions.save(transaction);
        audit(application, "CARD_PAYMENT", application.getCustomerIdentifier(),
                "Repayment of " + transaction.getAmount() + " debited from NOVA account");
        return saved;
    }

    private void declinePayment(String operationId) {
        CreditCardTransaction transaction = transactions.findByTransactionReferenceForUpdate(operationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit-card payment not found"));
        if (transaction.getStatus() == CreditCardTransactionStatus.PENDING) {
            transaction.setStatus(CreditCardTransactionStatus.DECLINED);
            transactions.save(transaction);
        }
    }

    private BigDecimal nextInstallment(CreditCardRepaymentPlan plan) {
        return plan.getInstallmentsPaid() + 1 >= plan.getTenureMonths()
                ? plan.getRemainingAmount() : plan.getMonthlyInstallment();
    }

    private String accountFingerprint(String accountNumber) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(accountNumber.trim().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private CreditCardPaymentResponse paymentResponse(CreditCardTransaction transaction) {
        CreditCardApplication application = applications.findById(transaction.getApplication().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card not found"));
        CreditCardRepaymentPlan plan = !transaction.isConvertedToEmi() || transaction.getRepaymentPlanId() == null
                ? null : repaymentPlans.findById(transaction.getRepaymentPlanId()).orElse(null);
        return new CreditCardPaymentResponse(
                transaction.getTransactionReference(),
                application.getId(),
                transaction.getAmount(),
                application.getOutstandingAmount(),
                application.getMaskedCardNumber(),
                plan == null ? null : plan.getTenureMonths(),
                plan == null ? null : plan.getMonthlyInstallment(),
                plan == null ? null : Math.max(0, plan.getTenureMonths() - plan.getInstallmentsPaid()),
                plan == null ? null : plan.getNextDueDate());
    }

    @Transactional(readOnly = true)
    public CreditCardCashAdvanceQuoteResponse quoteCashAdvance(Long applicationId, BigDecimal amount,
                                                                String customerIdentifier) {
        CreditCardApplication application = owned(applicationId, customerIdentifier);
        if (!application.isCardActive() || application.getStatus() != CreditCardApplicationStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Card is not active");
        }
        validateCashAdvanceAmount(amount);
        BigDecimal fee = calculateCashAdvanceFee(amount);
        BigDecimal total = amount.add(fee).setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal available = application.getAvailableCredit() == null
                ? application.getCreditLimit() : application.getAvailableCredit();
        if (available == null || available.compareTo(total) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cash advance plus fee exceeds available credit");
        }
        return new CreditCardCashAdvanceQuoteResponse(amount.setScale(2, java.math.RoundingMode.HALF_UP),
                fee, total, available.subtract(total), cashAdvanceFeeRate, cashAdvanceMinimumFee);
    }

    private CreditCardTransaction prepareCashAdvance(Long applicationId, String customerId,
                                                       String operationId,
                                                       CreditCardCashAdvanceRequest request) {
        CreditCardApplication application = applications.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card not found"));
        if (!application.getCustomerIdentifier().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This card belongs to another customer");
        }
        CreditCardTransaction existing = transactions.findByTransactionReferenceForUpdate(operationId).orElse(null);
        if (existing != null) {
            if (!Objects.equals(existing.getApplication().getId(), applicationId)
                    || existing.getTransactionType() != CreditCardTransactionType.ATM_WITHDRAWAL
                    || existing.getCashAdvancePrincipal() == null
                    || existing.getCashAdvancePrincipal().compareTo(request.amount()) != 0
                    || existing.getCashAdvanceFee() == null
                    || existing.getCashAdvanceFee().compareTo(request.quotedFee()) != 0
                    || !Objects.equals(existing.getDestinationAccountLast4(),
                    lastFour(request.destinationAccountNumber()))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Operation ID has already been used for a different cash advance");
            }
            return existing;
        }
        if (!application.isCardActive() || application.getStatus() != CreditCardApplicationStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Card is not active");
        }
        validateCashAdvanceAmount(request.amount());
        BigDecimal fee = calculateCashAdvanceFee(request.amount());
        if (fee.compareTo(request.quotedFee()) != 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The cash-advance fee changed; request a fresh quote before proceeding");
        }
        BigDecimal total = request.amount().add(fee).setScale(2, java.math.RoundingMode.HALF_UP);
        if (total.precision() > 15) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cash advance exceeds the supported amount");
        }
        BigDecimal available = application.getAvailableCredit() == null
                ? application.getCreditLimit() : application.getAvailableCredit();
        if (available == null || available.compareTo(total) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cash advance plus fee exceeds available credit");
        }
        CreditCardTransaction transaction = new CreditCardTransaction()
                .setApplication(application)
                .setTransactionReference(operationId)
                .setTransactionType(CreditCardTransactionType.ATM_WITHDRAWAL)
                .setStatus(CreditCardTransactionStatus.PENDING)
                .setAmount(total)
                .setCashAdvancePrincipal(request.amount().setScale(2, java.math.RoundingMode.HALF_UP))
                .setCashAdvanceFee(fee)
                .setDestinationAccountLast4(lastFour(request.destinationAccountNumber()))
                .setMerchantName("NOVA account ending " + lastFour(request.destinationAccountNumber()))
                .setMerchantCategory("CASH_ADVANCE");
        transactions.save(transaction);
        BigDecimal outstanding = application.getOutstandingAmount() == null
                ? BigDecimal.ZERO : application.getOutstandingAmount();
        application.setOutstandingAmount(outstanding.add(total));
        application.setAvailableCredit(application.getCreditLimit().subtract(application.getOutstandingAmount()));
        applications.save(application);
        audit(application, "CASH_ADVANCE_PENDING", customerId,
                "Simulated cash advance " + operationId + " for " + request.amount()
                        + " with fee " + fee + " to NOVA account ending "
                        + lastFour(request.destinationAccountNumber()));
        return transaction;
    }

    private CreditCardTransaction completeCashAdvance(String operationId, String customerId) {
        CreditCardTransaction transaction = transactions.findByTransactionReferenceForUpdate(operationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cash advance not found"));
        if (transaction.getStatus() == CreditCardTransactionStatus.COMPLETED) return transaction;
        if (transaction.getStatus() != CreditCardTransactionStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cash advance is no longer pending");
        }
        transaction.setStatus(CreditCardTransactionStatus.COMPLETED);
        CreditCardTransaction saved = transactions.save(transaction);
        audit(saved.getApplication(), "CASH_ADVANCE_COMPLETED", customerId,
                "Simulated cash advance completed: " + operationId);
        return saved;
    }

    private void declineCashAdvance(String operationId, String customerId) {
        CreditCardTransaction transaction = transactions.findByTransactionReferenceForUpdate(operationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cash advance not found"));
        if (transaction.getStatus() != CreditCardTransactionStatus.PENDING) return;
        CreditCardApplication application = applications.findByIdForUpdate(transaction.getApplication().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card not found"));
        BigDecimal outstanding = application.getOutstandingAmount() == null
                ? BigDecimal.ZERO : application.getOutstandingAmount();
        application.setOutstandingAmount(outstanding.subtract(transaction.getAmount()).max(BigDecimal.ZERO));
        application.setAvailableCredit(application.getCreditLimit().subtract(application.getOutstandingAmount()));
        applications.save(application);
        transaction.setStatus(CreditCardTransactionStatus.DECLINED);
        transactions.save(transaction);
        audit(application, "CASH_ADVANCE_DECLINED", customerId,
                "Cash advance declined before destination account credit: " + operationId);
    }

    private String lastFour(String accountNumber) {
        String normalized = accountNumber == null ? "" : accountNumber.trim();
        return normalized.length() <= 4 ? normalized : normalized.substring(normalized.length() - 4);
    }

    private void validateCashAdvanceAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0
                || amount.stripTrailingZeros().scale() > 2 || amount.precision() > 15) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cash-advance amount must be positive and have at most two decimal places");
        }
    }

    private BigDecimal calculateCashAdvanceFee(BigDecimal amount) {
        return amount.multiply(cashAdvanceFeeRate).max(cashAdvanceMinimumFee)
                .setScale(2, java.math.RoundingMode.HALF_UP);
    }

    @Transactional
    public CreditCardTransactionResponse convertToEmi(Long applicationId, Long transactionId, int emiMonths, String customer) {
        CreditCardApplication a=activeCard(applicationId,customer);
        if (emiMonths<3 || emiMonths>60)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"EMI tenure must be between 3 and 60 months");

        CreditCardTransaction transaction=transactions.findByIdForUpdate(transactionId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Transaction not found"));
        if (!transaction.getApplication().getId().equals(applicationId) || transaction.isConvertedToEmi() || transaction.getTransactionType()!=CreditCardTransactionType.PURCHASE || transaction.getStatus()!=CreditCardTransactionStatus.COMPLETED || transaction.isUnauthorized())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Transaction cannot be converted to EMI");

        transaction.setConvertedToEmi(true)
                .setEmiMonths(emiMonths).
                setTransactionType(CreditCardTransactionType.EMI_CONVERSION);
        CreditCardTransaction saved=transactions.save(transaction);
        audit(a, "EMI_CONVERSION", customer, "Purchase converted to " + emiMonths + " monthly installments");
        return transactionResponse(saved);
    }

    @Transactional(readOnly=true)
    public List<CreditCardTransactionResponse> transactions(Long applicationId, String customer) {
        CreditCardApplication creditCardApplication=owned(applicationId,customer);
        return transactions.findAllByApplicationOrderByTransactionAtDesc(creditCardApplication).stream()
                .map(this::transactionResponse).toList();
    }

    @Transactional(readOnly=true)
    public List<CreditCardStatementResponse> statements(Long applicationId, String customer) {
        CreditCardApplication creditCardApplication=owned(applicationId,customer);
        return statements.findAllByApplicationOrderByPeriodEndDesc(creditCardApplication).stream().map(this::statementResponse).toList();
    }

    @Transactional
    public CreditCardStatementResponse generateStatement(Long applicationId, String customer) {
        CreditCardApplication creditCardApplication=owned(applicationId,customer);
        LocalDate end=LocalDate.now();
        LocalDate start=end.minusMonths(1).plusDays(1);

        Optional<CreditCardStatement> existing=statements.findByApplicationAndPeriodStartAndPeriodEnd(creditCardApplication,start,end);

        if(existing.isPresent())
            return statementResponse(existing.get());

        List<CreditCardTransaction> periodTransactions=transactions.findAllByApplicationOrderByTransactionAtDesc(creditCardApplication).stream()
            .filter(t -> t.getStatus() == CreditCardTransactionStatus.COMPLETED)
            .filter(t -> !t.getTransactionAt().toLocalDate().isBefore(start))
            .filter(t -> !t.getTransactionAt().toLocalDate().isAfter(end)).toList();

        BigDecimal purchases=periodTransactions.stream().filter(t -> t.getTransactionType()==CreditCardTransactionType.PURCHASE || t.getTransactionType()==CreditCardTransactionType.EMI_CONVERSION || t.getTransactionType()==CreditCardTransactionType.ATM_WITHDRAWAL).map(CreditCardTransaction::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);

        BigDecimal payments=periodTransactions.stream().filter(t -> t.getTransactionType()==CreditCardTransactionType.PAYMENT).map(CreditCardTransaction::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);

        BigDecimal closing=creditCardApplication.getOutstandingAmount()==null ? BigDecimal.ZERO : creditCardApplication.getOutstandingAmount();

        BigDecimal opening=statements.findAllByApplicationOrderByPeriodEndDesc(creditCardApplication).stream()
            .filter(s -> s.getPeriodEnd().isBefore(start))
            .findFirst()
            .map(CreditCardStatement::getClosingBalance)
            .orElseGet(() -> closing.subtract(purchases).add(payments).setScale(2,java.math.RoundingMode.HALF_UP));

        CreditCardStatement s=new CreditCardStatement().setApplication(creditCardApplication).setPeriodStart(start).setPeriodEnd(end)
            .setOpeningBalance(opening.setScale(2,java.math.RoundingMode.HALF_UP))
            .setTotalPurchases(purchases.setScale(2,java.math.RoundingMode.HALF_UP))
            .setTotalPayments(payments.setScale(2,java.math.RoundingMode.HALF_UP))
            .setClosingBalance(closing).setMinimumDue(closing.multiply(new BigDecimal("0.05")).setScale(2,java.math.RoundingMode.HALF_UP))
            .setPaymentDueDate(end.plusDays(20));
        return statementResponse(statements.save(s));
    }

    @Transactional
    public CreditCardDisputeResponse createDispute(Long applicationId, CreditCardDisputeRequest request, String customer) {
        CreditCardApplication a=owned(applicationId,customer);
        CreditCardTransaction t=transactions.findById(request.transactionId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Transaction not found"));
        if (!t.getApplication().getId().equals(applicationId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Transaction belongs to another card");
        t.setUnauthorized(true).setStatus(CreditCardTransactionStatus.DISPUTED); transactions.save(t);
        CreditCardDispute d=new CreditCardDispute().setApplication(a).setTransactionId(request.transactionId()).setReason(request.reason()).setDescription(request.description()).setStatus(CreditCardDisputeStatus.OPEN);
        CreditCardDispute saved=disputes.save(d);
        audit(a, "DISPUTE_OPENED", customer, "Dispute opened for transaction " + request.transactionId());
        return disputeResponse(saved);
    }

    @Transactional(readOnly=true)
    public List<CreditCardDisputeResponse> disputes(Long applicationId, String customer) {
        CreditCardApplication a=owned(applicationId,customer);
        return disputes.findAllByApplicationOrderByCreatedAtDesc(a).stream().map(this::disputeResponse).toList();
    }

    @Transactional(readOnly=true)
    public int rewardBalance(Long applicationId, String customer) {
        CreditCardApplication a=owned(applicationId,customer);
        return transactions.findAllByApplicationOrderByTransactionAtDesc(a).stream().mapToInt(CreditCardTransaction::getRewardPoints).sum();
    }

    @Transactional(readOnly=true)
    public PageResponse<CreditCardStaffActivityResponse> staffActivities(int page, int size) {
        Page<CreditCardStaffActivityResponse> result = transactions
                .findAllByOrderByTransactionAtDesc(PageRequest.of(page, size))
                .map(transaction -> {
            CreditCardApplication application = transaction.getApplication();
            return new CreditCardStaffActivityResponse(
                transaction.getId(),
                transaction.getTransactionReference(),
                application.getId(),
                application.getApplicationReference(),
                application.getCustomerIdentifier(),
                application.getCardReference(),
                application.getMaskedCardNumber(),
                application.getCreditCardProduct().getProductName(),
                application.getStatus(),
                creditLimit(application),
                outstandingAmount(application),
                availableCredit(application),
                application.getExpiryDate(),
                transaction.getTransactionType(),
                transaction.getStatus(),
                transaction.getAmount(),
                transaction.getCashAdvancePrincipal(),
                transaction.getCashAdvanceFee(),
                transaction.getDestinationAccountLast4(),
                transaction.getMerchantName(),
                transaction.getMerchantCategory(),
                transaction.getTransactionAt()
            );
        });
        return PageResponse.fromPage(result);
    }

    @Transactional(readOnly = true)
    public List<CreditCardDashboardResponse> customerDashboard() {
        String customerId = currentCustomerId();
        return applications.findAllByCustomerIdentifierOrderByCreatedAtDesc(customerId).stream()
                .map(application -> dashboardResponse(application,
                        repaymentPlans.findFirstByApplicationAndActiveTrue(application).orElse(null)))
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<CreditCardPortfolioResponse> staffPortfolio(int page, int size) {
        Page<CreditCardPortfolioResponse> result = applications.findAll(
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(application -> {
                    CreditCardRepaymentPlan plan =
                            repaymentPlans.findFirstByApplicationAndActiveTrue(application).orElse(null);
                    return new CreditCardPortfolioResponse(
                            application.getId(),
                            application.getApplicationReference(),
                            application.getCustomerIdentifier(),
                            application.getCustomerName(),
                            application.getMaskedCardNumber(),
                            application.getCreditCardProduct().getProductName(),
                            application.getStatus(),
                            creditLimit(application),
                            outstandingAmount(application),
                            availableCredit(application),
                            application.getCreditCardProduct().getAnnualInterestRate(),
                            plan == null ? null : nextInstallment(plan),
                            plan == null ? null : Math.max(0, plan.getTenureMonths() - plan.getInstallmentsPaid()),
                            plan == null ? null : plan.getNextDueDate());
                });
        return PageResponse.fromPage(result);
    }

    @Transactional(readOnly = true)
    public CreditCardTransactionDetailResponse staffTransactionDetail(Long transactionId) {
        CreditCardTransaction transaction = transactions.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Credit-card transaction not found"));
        CreditCardApplication application = transaction.getApplication();
        return new CreditCardTransactionDetailResponse(
                transaction.getId(),
                transaction.getTransactionReference(),
                transaction.getTransactionType(),
                transaction.getStatus(),
                transaction.getAmount(),
                transaction.getMerchantName(),
                transaction.getMerchantCategory(),
                transaction.getTransactionAt(),
                transaction.getCashAdvancePrincipal(),
                transaction.getCashAdvanceFee(),
                transaction.getDestinationAccountLast4(),
                transaction.getEmiMonths(),
                transaction.getEmiInterestRate(),
                transaction.getEmiPrincipal(),
                transaction.getRepaymentPlanId(),
                transaction.isConvertedToEmi(),
                transaction.getRewardPoints(),
                transaction.isUnauthorized(),
                application.getId(),
                application.getApplicationReference(),
                application.getCustomerIdentifier(),
                application.getCustomerName(),
                application.getCustomerEmail(),
                application.getCustomerMobile(),
                application.getCardReference(),
                application.getMaskedCardNumber(),
                application.getCreditCardProduct().getProductName(),
                application.getStatus(),
                application.isCardActive(),
                application.getExpiryDate(),
                creditLimit(application),
                outstandingAmount(application),
                availableCredit(application),
                application.getCreditCardProduct().getAnnualInterestRate());
    }

    private CreditCardDashboardResponse dashboardResponse(CreditCardApplication application,
                                                           CreditCardRepaymentPlan plan) {
        return new CreditCardDashboardResponse(
                application.getId(),
                application.getMaskedCardNumber(),
                application.getCreditCardProduct().getProductName(),
                application.getStatus(),
                creditLimit(application),
                outstandingAmount(application),
                availableCredit(application),
                application.getCreditCardProduct().getAnnualInterestRate(),
                plan == null ? null : nextInstallment(plan),
                plan == null ? null : Math.max(0, plan.getTenureMonths() - plan.getInstallmentsPaid()),
                plan == null ? null : plan.getNextDueDate());
    }

    private BigDecimal creditLimit(CreditCardApplication application) {
        return application.getCreditLimit() == null
                ? application.getCreditCardProduct().getMaxCreditLimit() : application.getCreditLimit();
    }

    private BigDecimal outstandingAmount(CreditCardApplication application) {
        return application.getOutstandingAmount() == null
                ? BigDecimal.ZERO : application.getOutstandingAmount();
    }

    private BigDecimal availableCredit(CreditCardApplication application) {
        return application.getAvailableCredit() == null
                ? creditLimit(application).subtract(outstandingAmount(application))
                : application.getAvailableCredit();
    }

    private CreditCardTransactionResponse transactionResponse(CreditCardTransaction t){return new CreditCardTransactionResponse(t.getId(),t.getTransactionReference(),t.getApplication().getId(),t.getTransactionType(),t.getStatus(),t.getAmount(),t.getMerchantName(),t.getMerchantCategory(),t.getEmiMonths(),t.isConvertedToEmi(),t.getRewardPoints(),t.isUnauthorized(),t.getTransactionAt(),t.getCashAdvancePrincipal(),t.getCashAdvanceFee(),t.getDestinationAccountLast4());}
    private void audit(CreditCardApplication application, String action, String actor, String details) {
        audits.save(new CreditCardAudit().setApplication(application).setAction(action).setActor(actor)
                .setPreviousStatus(application.getStatus().name()).setNewStatus(application.getStatus().name()).setDetails(details));
    }
    private CreditCardStatementResponse statementResponse(CreditCardStatement s){return new CreditCardStatementResponse(s.getId(),s.getApplication().getId(),s.getPeriodStart(),s.getPeriodEnd(),s.getOpeningBalance(),s.getTotalPurchases(),s.getTotalPayments(),s.getClosingBalance(),s.getMinimumDue(),s.getPaymentDueDate(),s.getGeneratedAt());}
    private CreditCardDisputeResponse disputeResponse(CreditCardDispute d){return new CreditCardDisputeResponse(d.getId(),d.getApplication().getId(),d.getTransactionId(),d.getReason(),d.getDescription(),d.getStatus(),d.getCreatedAt());}
}
