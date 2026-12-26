package com.botmg3002.canteen.security;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import com.botmg3002.canteen.model.User;
import com.botmg3002.canteen.model.UserRole;
import com.botmg3002.canteen.repository.UserRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserFilterTest {

    @Mock private UserRepository userRepository;
    @InjectMocks private UserFilter userFilter;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void missingHeaderStopsFilterChainWith401() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/order/today");
        MockHttpServletResponse res = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        userFilter.doFilter(req, res, chain);

        assertEquals(401, res.getStatus());
        assertNull(chain.getRequest());
    }

    @Test
    void invalidNumericHeaderStopsFilterChainWith400() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/order/today");
        req.addHeader("X-USER-ID", "abc");
        MockHttpServletResponse res = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        userFilter.doFilter(req, res, chain);

        assertEquals(400, res.getStatus());
        assertNull(chain.getRequest());
    }

    @Test
    void unknownUserStopsFilterChainWith401() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/order/today");
        req.addHeader("X-USER-ID", "999");
        MockHttpServletResponse res = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        userFilter.doFilter(req, res, chain);

        assertEquals(401, res.getStatus());
        assertNull(chain.getRequest());
    }

    @Test
    void validUserSetsSecurityContextAndContinuesChain() throws Exception {
        User user = new User();
        user.setId(7L);
        user.setEmail("john@example.com");
        user.setRole(UserRole.CUSTOMER);

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/order/history");
        req.addHeader("X-USER-ID", "7");
        MockHttpServletResponse res = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        when(userRepository.findById(7L)).thenReturn(Optional.of(user));

        userFilter.doFilter(req, res, chain);

        assertNotNull(chain.getRequest());
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(user, SecurityContextHolder.getContext().getAuthentication().getPrincipal());
    }
}
