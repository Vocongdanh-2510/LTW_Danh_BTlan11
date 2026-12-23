package vn.iotstar;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import vn.iotstar.dto.AuthResponse;
import vn.iotstar.dto.LoginRequest;
import vn.iotstar.service.AuthService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.open-browser=false"
)
@ActiveProfiles("test")
class StorefrontAndApiSecurityTests {

    @LocalServerPort
    private int port;

    @Autowired
    private AuthService authService;

    private final RestClient restClient = RestClient.create();

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private AuthResponse login(String username, String password) {
        LoginRequest req = new LoginRequest();
        req.setUsername(username);
        req.setPassword(password);
        return authService.login(req);
    }

    @Test
    void storefrontAndPublicPagesRenderSuccessfully() {
        for (String path : new String[]{"/", "/shop", "/cart", "/support", "/admin", "/login", "/jwt-lab"}) {
            ResponseEntity<String> res = restClient.get().uri(url(path)).retrieve().toEntity(String.class);
            assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        }
        ResponseEntity<String> productsApi = restClient.get().uri(url("/api/products")).retrieve().toEntity(String.class);
        assertThat(productsApi.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(productsApi.getBody()).contains("Laptop Dell XPS 15 OLED");
    }

    @Test
    void adminEndpointsRejectCustomerAndAllowAdmin() {
        AuthResponse userAuth = login("user01", "123456");
        AuthResponse adminAuth = login("admin", "123456");

        assertThatThrownBy(() -> restClient.get()
                .uri(url("/api/admin/dashboard"))
                .header("Authorization", "Bearer " + userAuth.getAccessToken())
                .retrieve()
                .toEntity(String.class))
                .isInstanceOf(HttpClientErrorException.Forbidden.class);

        ResponseEntity<String> adminRes = restClient.get()
                .uri(url("/api/admin/dashboard"))
                .header("Authorization", "Bearer " + adminAuth.getAccessToken())
                .retrieve()
                .toEntity(String.class);
        assertThat(adminRes.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(adminRes.getBody()).contains("totalProducts");
    }
}
