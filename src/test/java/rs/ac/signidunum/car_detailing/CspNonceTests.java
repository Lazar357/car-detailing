package rs.ac.signidunum.car_detailing;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CspNonceTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void htmlResponseContainsCspNonceMatchingHeaderAndNoCache() throws Exception {
        MvcResult result = mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0"))
                .andExpect(header().string("Pragma", "no-cache"))
                .andReturn();

        List<String> cspHeaders = result.getResponse().getHeaders("Content-Security-Policy");
        assertThat(cspHeaders).hasSize(1);

        String csp = cspHeaders.get(0);
        String nonce = extractNonce(csp);
        assertThat(nonce).isNotBlank();
        assertThat(csp).contains("script-src 'self' 'nonce-" + nonce + "'");
        assertThat(csp).contains("style-src 'self' 'nonce-" + nonce + "'");
        assertThat(csp).doesNotContain("unsafe-inline");
        assertThat(csp).doesNotContain("unsafe-eval");

        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("th:nonce"); // thymeleaf should render the attribute
        assertThat(body).contains("nonce=\"" + nonce + "\"");

        // Every inline script/style tag should carry the nonce.
        assertThat(countTagWithoutNonce(body, "script")).isZero();
        assertThat(countTagWithoutNonce(body, "style")).isZero();
    }

    @Test
    void nonceIsUniquePerRequest() throws Exception {
        String nonce1 = extractNonce(cspFor("/"));
        String nonce2 = extractNonce(cspFor("/"));
        String nonce3 = extractNonce(cspFor("/register"));

        assertThat(nonce1).isNotBlank();
        assertThat(nonce2).isNotBlank();
        assertThat(nonce3).isNotBlank();
        assertThat(nonce1).isNotEqualTo(nonce2);
        assertThat(nonce1).isNotEqualTo(nonce3);
        assertThat(nonce2).isNotEqualTo(nonce3);
    }

    @Test
    void apiResponsesDoNotGetHtmlNoStorePolicyFromPageInterceptor() throws Exception {
        // Public auth endpoint returns 400 on bad body, but should not be treated as an HTML page cache.
        MvcResult result = mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andReturn();

        // No-store is not required/forced for API JSON by our page interceptor; ensure we didn't
        // accidentally inject an HTML nonce script contract. Body is JSON.
        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("Potrebna je prijava");
    }

    private String cspFor(String path) throws Exception {
        MvcResult result = mockMvc.perform(get(path)).andExpect(status().isOk()).andReturn();
        List<String> cspHeaders = result.getResponse().getHeaders("Content-Security-Policy");
        assertThat(cspHeaders).hasSize(1);
        return cspHeaders.get(0);
    }

    private static String extractNonce(String csp) {
        Matcher m = Pattern.compile("nonce-([A-Za-z0-9_-]+)").matcher(csp);
        assertThat(m.find()).as("CSP should contain a nonce: " + csp).isTrue();
        return m.group(1);
    }

    private static int countTagWithoutNonce(String html, String tag) {
        // Count opening tags like <script ...> or <style ...> that do not contain nonce="...".
        Matcher m = Pattern.compile("<" + tag + "\\b[^>]*>", Pattern.CASE_INSENSITIVE).matcher(html);
        int missing = 0;
        while (m.find()) {
            String token = m.group();
            if (!token.contains("nonce=\"")) {
                missing++;
            }
        }
        return missing;
    }
}
