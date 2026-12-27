package com.botmg3002.canteen.security;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.botmg3002.canteen.model.Customer;
import com.botmg3002.canteen.model.User;
import com.botmg3002.canteen.model.UserRole;
import com.botmg3002.canteen.repository.AdminRepository;
import com.botmg3002.canteen.repository.CustomerRepository;
import com.botmg3002.canteen.repository.UserRepository;
import com.botmg3002.canteen.schema.auth.LoginRequest;
import com.botmg3002.canteen.schema.auth.LoginResponse;
import com.botmg3002.canteen.schema.auth.SignupRequest;
import com.botmg3002.canteen.schema.auth.SignupResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private AdminRepository adminRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;

    @InjectMocks private AuthService authService;

    @Test
    void signupAlwaysAssignsCustomerRoleEvenWhenAdminRequested() {
        SignupRequest request = new SignupRequest(
                "alice@example.com", "secret123", "ADMIN", 9999999999L, "Alice");

        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(42L);
            return u;
        });

        SignupResponse response = authService.signup(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals(UserRole.CUSTOMER, captor.getValue().getRole());
        assertNotNull(captor.getValue().getCustomer());
        assertNull(captor.getValue().getAdmin());
        assertEquals(UserRole.CUSTOMER, response.role());
        assertEquals(42L, response.id());
    }

    @Test
    void loginReturnsBearerJwtAccessToken() {
        User user = new User();
        user.setId(42L);
        user.setEmail("alice@example.com");
        user.setRole(UserRole.CUSTOMER);

        Customer customer = new Customer();
        customer.setId(7L);
        customer.setUser(user);

        UserDetailsImpl userDetails = new UserDetailsImpl(user);
        Authentication auth = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(customerRepository.findByUserId(42L)).thenReturn(Optional.of(customer));
        when(jwtService.generateAccessToken(new AuthenticatedUser(42L, "alice@example.com", UserRole.CUSTOMER, 7L, null, null)))
                .thenReturn("signed-jwt-token");
        when(jwtService.getAccessTokenTtlSeconds()).thenReturn(3600L);

        LoginResponse response = authService.login(new LoginRequest("alice@example.com", "secret123"));

        assertEquals("signed-jwt-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(3600L, response.expiresIn());
        assertEquals(42L, response.userId());
        assertEquals("CUSTOMER", response.role());
    }
}
