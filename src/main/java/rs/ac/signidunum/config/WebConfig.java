package rs.ac.signidunum.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import rs.ac.signidunum.security.CspNonceInterceptor;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final CspNonceInterceptor cspNonceInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(cspNonceInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/css/**",
                        "/js/**",
                        "/pictures/**",
                        "/fontawesome-free-6.7.2-web/**",
                        "/bootstrap-5.3.9-dist/**",
                        "/webfonts/**",
                        "/favicon.ico",
                        "/error"
                );
    }
}
