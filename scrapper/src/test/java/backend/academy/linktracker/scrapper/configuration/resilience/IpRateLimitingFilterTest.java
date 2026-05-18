package backend.academy.linktracker.scrapper.configuration.resilience;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.scrapper.properties.RateLimitProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

public class IpRateLimitingFilterTest {

    @Test
    void doFilter_whenLimitExceeded_return429() throws Exception {
        IpRateLimitingFilter filter = filter(2);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request("127.0.0.1", "/links"), new MockHttpServletResponse(), chain);
        filter.doFilter(request("127.0.0.1", "/links"), new MockHttpServletResponse(), chain);

        MockHttpServletResponse rejected = new MockHttpServletResponse();
        filter.doFilter(request("127.0.0.1", "/links"), rejected, chain);

        assertThat(rejected.getStatus()).isEqualTo(429);
        assertThat(rejected.getContentAsString()).contains("\"code\":\"429\"");
        verify(chain, times(2)).doFilter(any(ServletRequest.class), any(ServletResponse.class));
    }

    @Test
    void doFilter_usesSeparateLimitForDifferentIps() throws Exception {
        IpRateLimitingFilter filter = filter(1);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request("127.0.0.1", "/links"), new MockHttpServletResponse(), chain);
        filter.doFilter(request("10.0.0.1", "/links"), new MockHttpServletResponse(), chain);

        verify(chain, times(2)).doFilter(any(ServletRequest.class), any(ServletResponse.class));
    }

    private static IpRateLimitingFilter filter(int limitForPeriod) {
        RateLimitProperties properties = new RateLimitProperties();
        properties.setLimitForPeriod(limitForPeriod);
        properties.setLimitRefreshPeriod(Duration.ofMinutes(1));
        properties.setTimeoutDuration(Duration.ZERO);

        return new IpRateLimitingFilter(properties, new ObjectMapper());
    }

    private static MockHttpServletRequest request(String remoteAddr, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setRemoteAddr(remoteAddr);
        return request;
    }
}
