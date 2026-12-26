package com.botmg3002.canteen.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.botmg3002.canteen.exception.UserAlreadyExistsException;
import com.botmg3002.canteen.model.Customer;
import com.botmg3002.canteen.model.User;
import com.botmg3002.canteen.model.UserRole;
import com.botmg3002.canteen.repository.UserRepository;
import com.botmg3002.canteen.schema.auth.LoginRequest;
import com.botmg3002.canteen.schema.auth.LoginResponse;
import com.botmg3002.canteen.schema.auth.SignupRequest;
import com.botmg3002.canteen.schema.auth.SignupResponse;

@RequiredArgsConstructor
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;

    public LoginResponse login(LoginRequest loginRequest) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.email(), loginRequest.password()));

        UserDetailsImpl userDetails = (UserDetailsImpl) auth.getPrincipal();
        User user = userDetails.getUser();
        return new LoginResponse(user.getId(), user.getRole().name());
    }

    @Transactional
    public SignupResponse signup(SignupRequest signupRequest) {
        if (userRepository.findByEmail(signupRequest.email()).isPresent()) {
            throw new UserAlreadyExistsException(
                    "User with email " + signupRequest.email() + " already exists");
        }

        User newUser = new User();
        newUser.setEmail(signupRequest.email());
        newUser.setPassword(passwordEncoder.encode(signupRequest.password()));
        // Public signup always creates a CUSTOMER; admins must be provisioned out-of-band with a canteen.
        newUser.setRole(UserRole.CUSTOMER);

        Customer customer = new Customer();
        customer.setName(signupRequest.name());
        customer.setPhone(signupRequest.phone());
        customer.setUser(newUser);
        newUser.setCustomer(customer);

        newUser = userRepository.save(newUser);

        return new SignupResponse(
                newUser.getId(),
                newUser.getCustomer().getName(),
                newUser.getCustomer().getPhone(),
                newUser.getEmail(),
                newUser.getRole());
    }
}
