package com.nova.bank.auth.controllers;
import com.nova.bank.auth.dto.*;
import com.nova.bank.auth.dto.request.ChangePasswordRequest;
import com.nova.bank.auth.dto.request.OtpRequestDto;
import com.nova.bank.auth.dto.request.OtpVerifyRequestDto;
import com.nova.bank.auth.entites.User;
import com.nova.bank.auth.exception.ResourceNotFound;
import com.nova.bank.auth.repositories.UserRepository;
import com.nova.bank.auth.security.JwtHelper;
import com.nova.bank.auth.services.OtpService;
import com.nova.bank.auth.services.UserService;
import io.jsonwebtoken.JwtException;
import jakarta.validation.Valid;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtHelper jwtHelper;
    private final UserService userService;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;

    public AuthController(AuthenticationManager authenticationManager, UserDetailsService userDetailsService, JwtHelper jwtHelper, UserService userService, UserRepository userRepository, ModelMapper modelMapper, PasswordEncoder passwordEncoder, OtpService otpService) {
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtHelper = jwtHelper;
        this.userService = userService;
        this.userRepository = userRepository;
        this.modelMapper = modelMapper;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {

        // generate the token

        try {
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(loginRequest.username(), loginRequest.password());
            this.authenticationManager.authenticate(authentication);

            //generate the token

            UserDetails userDetails = userDetailsService.loadUserByUsername(loginRequest.username());

            String token = jwtHelper.generateAccessToken(userDetails);
            String refreshToken = jwtHelper.generateRefreshToken(userDetails);

            User user = userRepository.findByEmail(loginRequest.username()).orElseThrow(() -> new UsernameNotFoundException("User not exists in database"));
            JwtResponse jwtResponse = new JwtResponse(
                    token,
                    refreshToken,
                    modelMapper.map(user, UserDto.class)

            );

            return new ResponseEntity<>(jwtResponse, HttpStatus.OK);


        } catch (BadCredentialsException e) {
            System.out.println("Invalid Credential ");
            ErrorResponse errorResponse = new ErrorResponse("Username and Password entered is incorrect : ", 401, false);

            return new ResponseEntity<>(errorResponse, HttpStatus.UNAUTHORIZED);
        }
    }

    @PostMapping("/register")
    public ResponseEntity<String> register(@Valid @RequestBody RegisterRequest request) {
        userService.registerUser(request);

        return new ResponseEntity<>("Register Successfully", HttpStatus.CREATED);
    }


    @PostMapping("/refresh-token")
    public ResponseEntity<?> refreshToken(@RequestBody(required = false) Object body) {
        String refreshToken = null;

        if (body instanceof String s) {
            refreshToken = s;
        } else if (body instanceof java.util.Map<?, ?> map) {
            Object v = map.get("refreshToken");
            if (v != null) refreshToken = v.toString();
        }

        if (refreshToken == null || refreshToken.isBlank()) {
            return new ResponseEntity<>(
                    new ErrorResponse("Refresh token is required.", 400, false),
                    HttpStatus.BAD_REQUEST
            );
        }

        try {
            if (!jwtHelper.isRefreshToken(refreshToken)) {
                return new ResponseEntity<>(
                        new ErrorResponse("Refresh token is invalid or expired.", 401, false),
                        HttpStatus.UNAUTHORIZED
                );
            }

            String username = jwtHelper.getUsernameFromToken(refreshToken);
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);

            if (!jwtHelper.isTokenValid(refreshToken, userDetails)) {
                return new ResponseEntity<>(
                        new ErrorResponse("Refresh token is invalid or expired.", 401, false),
                        HttpStatus.UNAUTHORIZED
                );
            }

            String accessToken = jwtHelper.generateAccessToken(userDetails);
            String newRefreshToken = jwtHelper.generateRefreshToken(userDetails);
            User user = userRepository.findByEmail(username)
                    .orElseThrow(() -> new ResourceNotFound("username not found"));

            return new ResponseEntity<>(
                    new JwtResponse(accessToken, newRefreshToken, modelMapper.map(user, UserDto.class)),
                    HttpStatus.OK
            );
        } catch (JwtException | IllegalArgumentException e) {
            return new ResponseEntity<>(
                    new ErrorResponse("Refresh token is invalid or expired.", 401, false),
                    HttpStatus.UNAUTHORIZED
            );
        }
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @RequestBody ChangePasswordRequest request,
            java.security.Principal principal) { // Gets the logged-in user's email

        User user = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        // 1. Verify old password
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            return new ResponseEntity<>(
                    new ErrorResponse("Incorrect current password", 400, false),
                    HttpStatus.BAD_REQUEST
            );
        }

        // 2. Encode and save new password
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        return new ResponseEntity<>("Password changed successfully", HttpStatus.OK);
    }


    @PostMapping("/otp/request")
    public ResponseEntity<OtpRequestResponse> requestOtp(@Valid @RequestBody OtpRequestDto request) {

        String requestId = otpService.requestOtp(request.mobileNumber(), request.dob());

        OtpRequestResponse response = new OtpRequestResponse(" OTP has been sent.", requestId, 60);

        return ResponseEntity.ok(response);
    }


    @PostMapping("/otp/verify")
    public ResponseEntity<?> verifyOtp(@Valid @RequestBody OtpVerifyRequestDto request) {

        boolean verified = otpService.verifyOtp(request.requestId(), request.mobileNumber(), request.otp());

        if (!verified) {
            return ResponseEntity.badRequest().body("Invalid or expired OTP");
        }



        User user = userRepository.findByPhone(request.mobileNumber()).orElseThrow(() -> new ResourceNotFound("User not found for the provided mobile number"));


        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());

        String token = jwtHelper.generateAccessToken(userDetails);

        String refreshToken = jwtHelper.generateRefreshToken(userDetails);

        UserDto userDto = modelMapper.map(user, UserDto.class);

        JwtResponse jwtResponse = new JwtResponse(token, refreshToken, userDto);

        return ResponseEntity.ok(jwtResponse);
    }

    @GetMapping("/mobile/{mobileNumber}/exists")
    public ResponseEntity<Boolean> checkMobileNumberExists(@PathVariable String mobileNumber) {
        boolean exists = userRepository.existsByPhone(mobileNumber);
        return ResponseEntity.ok(exists);
    }
}

