package com.nova.bank.credit_card.controllers;

import com.nova.bank.credit_card.dto.request.CreditCardDocumentReviewRequest;
import com.nova.bank.credit_card.dto.response.CreditCardDocumentResponse;
import com.nova.bank.credit_card.clients.CustomerClient;
import com.nova.bank.credit_card.clients.CustomerProfileResponse;
import com.nova.bank.credit_card.entities.CreditCardApplication;
import com.nova.bank.credit_card.entities.CreditCardDocument;
import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;
import com.nova.bank.credit_card.enums.CreditCardDocumentType;
import com.nova.bank.credit_card.repositories.CreditCardApplicationRepository;
import com.nova.bank.credit_card.repositories.CreditCardDocumentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/credit-card")
public class CreditCardDocumentController {
    private final CreditCardApplicationRepository applications;
    private final CreditCardDocumentRepository documents;
    private final CustomerClient customerClient;

    @Value("${credit-card.document-upload-dir:uploads/credit-card}")
    private String uploadDir;

    public CreditCardDocumentController(CreditCardApplicationRepository applications, CreditCardDocumentRepository documents,
                                        CustomerClient customerClient) {
        this.applications=applications; this.documents=documents; this.customerClient=customerClient;
    }

    @PostMapping(value="/applications/{applicationId}/documents", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CreditCardDocumentResponse> upload(@PathVariable Long applicationId, @RequestParam("documentType") CreditCardDocumentType documentType, @RequestParam("file") MultipartFile file, Principal principal) throws IOException {
        String customer=requirePrincipal(principal);
        if(file.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Document file is required");
        if(file.getSize()>5*1024*1024)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Document must not exceed 5 MB");
        String contentType=file.getContentType()==null?"":file.getContentType().toLowerCase();

        if(!Set.of("application/pdf","image/jpeg","image/png").contains(contentType))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Only PDF, JPG and PNG documents are allowed");

        CreditCardApplication application=owned(applicationId,customer);
        if (application.getStatus() != CreditCardApplicationStatus.DRAFT
                && application.getStatus() != CreditCardApplicationStatus.ADDITIONAL_INFORMATION_REQUIRED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Documents can only be uploaded to a draft or information-requested application");
        }

        Path directory=Paths.get(uploadDir).toAbsolutePath();
        Files.createDirectories(directory);

        String originalName=file.getOriginalFilename()==null?"document":file.getOriginalFilename();
        String safeName=UUID.randomUUID()+"_"+originalName.replaceAll("[^a-zA-Z0-9._-]","_");
        Path target=directory.resolve(safeName);
        Files.copy(file.getInputStream(),target,StandardCopyOption.REPLACE_EXISTING);
        CreditCardDocument document=new CreditCardDocument()
        .setApplication(application)
        .setDocumentType(documentType)
        .setFileName(file.getOriginalFilename())
        .setStoredPath(target.toString());
        CreditCardDocument saved=documents.save(document);
        return ResponseEntity.status(HttpStatus.CREATED).body(response(saved));
    }

    @GetMapping("/applications/{applicationId}/documents")
    public ResponseEntity<List<CreditCardDocumentResponse>> list(@PathVariable Long applicationId,Principal principal){
        String customer=requirePrincipal(principal);
        CreditCardApplication application=owned(applicationId,customer);
        return ResponseEntity.ok(documents.findAllByApplicationOrderByUploadedAtDesc(application).stream().map(this::response).toList());
    }

    @GetMapping("/staff/applications/{applicationId}/documents")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN','ROLE_KYC_OFFICER','KYC_OFFICER')")
    public ResponseEntity<List<CreditCardDocumentResponse>> listForReview(@PathVariable Long applicationId) {
        CreditCardApplication application=applications.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Credit card application not found"));
        return ResponseEntity.ok(documents.findAllByApplicationOrderByUploadedAtDesc(application).stream().map(this::response).toList());
    }

    @GetMapping("/staff/applications/{applicationId}/documents/{documentId}/content")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN','ROLE_KYC_OFFICER','KYC_OFFICER')")
    public ResponseEntity<Resource> contentForReview(@PathVariable Long applicationId, @PathVariable Long documentId) throws IOException {
        CreditCardDocument document=findApplicationDocument(applicationId, documentId);
        Path stored=Paths.get(document.getStoredPath()).toRealPath();
        Path root=Paths.get(uploadDir).toAbsolutePath().normalize().toRealPath();
        if (!stored.startsWith(root) || !Files.isRegularFile(stored)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Document file not found");
        }
        String contentType=Files.probeContentType(stored);
        if (contentType==null) contentType=MediaType.APPLICATION_OCTET_STREAM_VALUE;
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(contentType))
                .contentLength(Files.size(stored)).body(new UrlResource(stored.toUri()));
    }

    @PatchMapping("/staff/applications/{applicationId}/documents/{documentId}/review")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN','ROLE_KYC_OFFICER','KYC_OFFICER')")
    public ResponseEntity<CreditCardDocumentResponse> review(@PathVariable Long applicationId,
            @PathVariable Long documentId, @RequestBody @jakarta.validation.Valid CreditCardDocumentReviewRequest request,
            Principal principal) {
        requirePrincipal(principal);
        CreditCardDocument document=findApplicationDocument(applicationId,documentId);
        document.setVerified(request.verified());
        document.setReviewedBy(principal.getName());
        document.setReviewNotes(request.reviewNotes());
        return ResponseEntity.ok(response(documents.save(document)));
    }

    private CreditCardDocument findApplicationDocument(Long applicationId, Long documentId) {
        CreditCardDocument document=documents.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Credit card document not found"));
        if (!document.getApplication().getId().equals(applicationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Credit card document not found for this application");
        }
        return document;
    }

    private CreditCardApplication owned(Long id,String customer){
        CreditCardApplication application=applications.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Credit card application not found"));
        CustomerProfileResponse profile=customerClient.getCurrentProfile();
        if(profile==null || profile.customerId()==null || profile.customerId().isBlank())
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"A verified customer profile is required");
        if(!application.getCustomerIdentifier().equals(profile.customerId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"This application belongs to another customer");
        return application;
    }
    private String requirePrincipal(Principal principal){
        if(principal==null || principal.getName()==null || principal.getName().isBlank() || "anonymousUser".equals(principal.getName())) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Customer authentication is required");
        return principal.getName();
    }
    private CreditCardDocumentResponse response(CreditCardDocument d){return new CreditCardDocumentResponse(d.getId(),d.getApplication().getId(),d.getDocumentType(),d.getFileName(),d.isVerified(),d.getReviewedBy(),d.getReviewNotes(),d.getUploadedAt());}
}
