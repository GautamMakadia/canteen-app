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
import com.botmg3002.canteen.repository.CanteenStaffRepository;
import com.botmg3002.canteen.repository.CustomerRepository;
import com.botmg3002.canteen.repository.UserRepository;
import com.botmg3002.canteen.schema.auth.LoginRequest;
import com.botmg3002.canteen.schema.auth.LoginResponse;
import com.botmg3002.canteen.schema.auth.SignupRequest;
import com.botmg3002.canteen.schema.auth.SignupResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private CanteenStaffRepository canteenStaffRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;

    @InjectMocks private AuthService authService;

    @Test
    void signupAlwaysAssignsCustomerRoleEvenWhenStaffRequested() {
        SignupRequest request = new SignupRequest(
                "alice@example.com", "secret123", "CANTEEN_STAFF", 9999999999L, "Alice");

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(42L);
            return u;
        });
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setId(c.getUser().getId());
            return c;
        });

        SignupResponse response = authService.signup(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals(UserRole.CUSTOMER, userCaptor.getValue().getRole());

        ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(customerCaptor.capture());
        assertNotNull(customerCaptor.getValue().getUser());
        assertEquals(UserRole.CUSTOMER, customerCaptor.getValue().getRole());
        assertEquals(42L, customerCaptor.getValue().getId());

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
        customer.setId(42L);
        customer.setUser(user);

        UserDetailsImpl userDetails = new UserDetailsImpl(user);
        Authentication auth = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(customerRepository.findById(42L)).thenReturn(Optional.of(customer));
        when(jwtService.generateAccessToken(new AuthenticatedUser(42L, "alice@example.com", UserRole.CUSTOMER, 42L, null, null)))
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
