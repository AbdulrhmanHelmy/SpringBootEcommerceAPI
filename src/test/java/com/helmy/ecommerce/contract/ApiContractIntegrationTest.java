package com.helmy.ecommerce.contract;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.helmy.ecommerce.auth.SessionService;
import com.helmy.ecommerce.configuration.DevelopmentSeed;
import com.helmy.ecommerce.notification.NotificationDelivery;
import com.helmy.ecommerce.notification.NotificationOutboxService;
import com.helmy.ecommerce.notification.NotificationType;
import com.helmy.ecommerce.notification.NotificationWorker;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import java.time.ZoneOffset;
import com.helmy.ecommerce.user.Role;
import com.helmy.ecommerce.user.User;
import com.helmy.ecommerce.user.UserRepository;
import com.helmy.ecommerce.DatabaseMigrationTestConfiguration;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(properties = "spring.config.location=classpath:/application-test.properties")
@ActiveProfiles("test")
@Import(DatabaseMigrationTestConfiguration.class)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@EnabledIfEnvironmentVariable(named = "ECOMMERCE_TEST_MYSQL_URL",
        matches = "jdbc:mysql://127\\.0\\.0\\.1:[0-9]+/ecommerce_phase1_test")
class ApiContractIntegrationTest {
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> System.getenv("ECOMMERCE_TEST_MYSQL_URL"));
        properties.add("spring.datasource.username", () -> System.getenv("ECOMMERCE_TEST_MYSQL_USERNAME"));
        properties.add("spring.datasource.password", () -> System.getenv("ECOMMERCE_TEST_MYSQL_PASSWORD"));
        properties.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        properties.add("spring.flyway.enabled", () -> "true");
        properties.add("spring.flyway.clean-disabled", () -> "false");
        properties.add("spring.jpa.properties.hibernate.generate_statistics", () -> "true");
        properties.add("spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access", () -> "true");
    }

    @Autowired EntityManagerFactory entityManagerFactory;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired SessionService sessions;
    @Autowired PasswordEncoder encoder;
    @Autowired NotificationOutboxService outbox;
    @Autowired NotificationWorker worker;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactions;
    @MockitoSpyBean NotificationDelivery delivery;
    @MockitoBean JavaMailSender mailSender;
    @MockitoBean Cloudinary cloudinary;

    @Test
    void catalogReturnsValidatedDtosAndDeterministicPages() throws Exception {
        String admin = token(Role.ADMIN);
        String customer = token(Role.USER);
        String category = unique("category");
        mvc.perform(json(post("/v1/categories/admin"), Map.of("name", category), customer))
                .andExpect(status().isForbidden());
        long categoryId = createCategory(admin, category);
        long firstId = createProduct(admin, category, unique("product"), 6, 19.95);
        long secondId = createProduct(admin, category, unique("product"), 2, 25.00);

        mvc.perform(get("/v1/categories/" + categoryId + "/products").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.category.id").value(categoryId))
                .andExpect(jsonPath("$.data.products.items[0].id").value(firstId))
                .andExpect(jsonPath("$.data.products.totalElements").value(2))
                .andExpect(jsonPath("$.data.products.totalPages").value(2))
                .andExpect(jsonPath("$.data.products.count").value(1))
                .andExpect(jsonPath("$.data.products.sort[0].property").value("id"))
                .andExpect(jsonPath("$.data.products.sort[0].direction").value("ASC"))
                .andExpect(jsonPath("$.data.products.last").value(false));
        mvc.perform(get("/v1/product/category").param("categoryName", category).param("page", "1").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].id").value(secondId))
                .andExpect(jsonPath("$.data.last").value(true));
        mvc.perform(get("/v1/product/" + firstId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.category.id").value(categoryId))
                .andExpect(jsonPath("$.data.images").isArray())
                .andExpect(jsonPath("$.data.pubID").doesNotExist());
        mvc.perform(get("/product/" + firstId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(firstId));
        mvc.perform(get("/v1/categories").param("size", "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1));
        mvc.perform(get("/v1/categories/search").param("name", "does-not-exist"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(json(put("/v1/product/admin/" + firstId), product(category, "Updated", 8, 24.00), admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.name").value("Updated"));
        mvc.perform(delete("/v1/product/admin/" + secondId).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/v1/product/" + secondId)).andExpect(status().isNotFound());
    }

    @Test
    void validationAndErrorsHaveSafeCorrelation(CapturedOutput logs) throws Exception {
        String admin = token(Role.ADMIN);
        var invalid = mvc.perform(json(post("/v1/product/admin"), Map.of("name", "", "stock", -1), admin))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.violations").isNotEmpty())
                .andExpect(header().exists("X-Request-Id")).andReturn().getResponse();
        JsonNode error = mapper.readTree(invalid.getContentAsString());
        assertThat(error.get("requestId").asString()).isEqualTo(invalid.getHeader("X-Request-Id"));
        assertThat(invalid.getContentAsString()).doesNotContain("rejectedValue", "stackTrace");
        JsonNode requestLog = logs.getAll().lines().filter(line -> line.startsWith("{")
                        && line.contains(invalid.getHeader("X-Request-Id")) && line.contains("HTTP request completed"))
                .map(mapper::readTree).findFirst().orElseThrow();
        assertThat(requestLog.get("requestId").asString()).isEqualTo(invalid.getHeader("X-Request-Id"));
        assertThat(requestLog.get("method").asString()).isEqualTo("POST");
        assertThat(requestLog.get("route").asString()).isEqualTo("/v1/product/admin");
        assertThat(requestLog.get("status").intValue()).isEqualTo(400);
        assertThat(requestLog.get("durationMs").isNumber()).isTrue();
        assertThat(requestLog.toString()).doesNotContain(admin);
        mvc.perform(get("/v1/product").param("size", "101"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.violations[0].field").value("size"));
        mvc.perform(get("/v1/product").param("page", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/v1/product/0")).andExpect(status().isBadRequest());
        mvc.perform(post("/v1/product/admin/1").header("Authorization", bearer(admin)))
                .andExpect(status().isMethodNotAllowed()).andExpect(header().exists("Allow"));
        mvc.perform(post("/v1/product/admin").contentType("text/plain").content("not-json")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(get("/v1/cart")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(header().exists("X-Request-Id"));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.info.version").value("1.0"))
                .andExpect(jsonPath("$.paths['/v1/product'].get.security").isEmpty())
                .andExpect(jsonPath("$.paths['/v1/product/admin'].post['x-roles'][0]").value("ADMIN"))
                .andExpect(jsonPath("$.paths['/v1/product/admin'].post.responses['201']").exists())
                .andExpect(jsonPath("$.components.schemas.ApiError").exists())
                .andExpect(jsonPath("$.paths['/v1/product/admin'].post.responses['400'].content['application/json'].schema['$ref']").value("#/components/schemas/ApiError"))
                .andExpect(jsonPath("$.paths['/product'].get.deprecated").value(true));
    }

    @Test
    void cartWishlistCouponOrderAndPaymentUseBoundedDtosAndOwnership() throws Exception {
        String admin = token(Role.ADMIN);
        String customer = token(Role.USER);
        String other = token(Role.USER);
        String category = unique("category");
        createCategory(admin, category);
        long productId = createProduct(admin, category, "Fixture product", 20, 100);
        String couponCode = "SAVE" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        Map<String, Object> coupon = Map.of("code", couponCode, "discountType", "FIXED", "discountValue", 5,
                "expiryDate", LocalDate.now().plusDays(7).toString(), "minOrderValue", 10, "maxUsage", 5);
        long couponId = data(mvc.perform(json(post("/v1/admin/coupon"), coupon, admin))
                .andExpect(status().isCreated())).get("id").longValue();
        mvc.perform(json(put("/v1/admin/coupon/" + couponId), Map.of("maxUsage", 7), admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.maxUsage").value(7));
        mvc.perform(get("/v1/admin/coupon").header("Authorization", bearer(admin)).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").isNumber());
        mvc.perform(get("/v1/admin/coupon").header("Authorization", bearer(customer)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/v1/cart").param("productId", "" + productId).param("quantity", "-1")
                        .header("Authorization", bearer(customer))).andExpect(status().isBadRequest());
        mvc.perform(post("/v1/cart").param("productId", "" + productId).param("quantity", "2")
                        .header("Authorization", bearer(customer))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cartItemList[0].quantity").value(2))
                .andExpect(jsonPath("$.data.user").doesNotExist());
        mvc.perform(post("/v1/cart/update").param("productId", "" + productId).param("quantity", "0")
                        .header("Authorization", bearer(customer))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cartItemList").isEmpty());
        mvc.perform(post("/v1/cart").param("productId", "" + productId).param("quantity", "1")
                        .header("Authorization", bearer(customer))).andExpect(status().isOk());
        mvc.perform(post("/v1/favourite/add").param("productId", "" + productId).header("Authorization", bearer(customer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.products[0].id").value(productId))
                .andExpect(jsonPath("$.data.user").doesNotExist());
        mvc.perform(post("/v1/favourite/add").param("productId", "" + productId).header("Authorization", bearer(customer)))
                .andExpect(status().isConflict());
        mvc.perform(delete("/v1/favourite").header("Authorization", bearer(customer))).andExpect(status().isNoContent());

        long orderId = data(mvc.perform(json(post("/v1/orders/checkout"),
                        Map.of("address", "123 Example Street", "phone1", "+201111111111", "couponCode", couponCode), customer))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.totalAmount").value(95.0))
                .andExpect(jsonPath("$.data.orderItems[0].price").value(100.0))
                .andExpect(jsonPath("$.data.user").doesNotExist())).get("id").longValue();
        mvc.perform(get("/v1/orders/" + orderId).header("Authorization", bearer(other)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/v1/orders/all").header("Authorization", bearer(admin)).param("size", "100"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[?(@.id == " + orderId + ")]").isNotEmpty());
        mvc.perform(post("/v1/payment/test").param("orderId", "" + orderId).header("Authorization", bearer(other)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/v1/payment/test").param("orderId", "" + orderId).header("Authorization", bearer(customer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.orderId").value(orderId))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.method").value("TEST"))
                .andExpect(jsonPath("$.data.user").doesNotExist()).andExpect(jsonPath("$.data.order").doesNotExist());
    }

    @Test
    void imageUploadChecksBytesAndUsesOnlySecureProviderUrl() throws Exception {
        String admin = token(Role.ADMIN);
        String customer = token(Role.USER);
        String category = unique("category");
        createCategory(admin, category);
        long productId = createProduct(admin, category, "Image product", 2, 10);
        String path = "/v1/product/admin/img/" + productId;
        MockMultipartFile invalid = new MockMultipartFile("image", "fake.png", "image/png", new byte[]{1, 2, 3});
        mvc.perform(multipart(path).file(invalid).header("Authorization", bearer(admin)))
                .andExpect(status().isBadRequest());
        MockMultipartFile oversized = new MockMultipartFile("image", "large.png", "image/png", new byte[5 * 1024 * 1024 + 1]);
        mvc.perform(multipart(path).file(oversized).header("Authorization", bearer(admin)))
                .andExpect(status().is(413));
        ByteArrayOutputStream wideImage = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(4097, 1, BufferedImage.TYPE_INT_RGB), "png", wideImage);
        MockMultipartFile tooWide = new MockMultipartFile("image", "wide.png", "image/png", wideImage.toByteArray());
        mvc.perform(multipart(path).file(tooWide).header("Authorization", bearer(admin)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(cloudinary);
        Uploader uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(), anyMap())).thenReturn(Map.of("secure_url", "https://example.test/product.png",
                "public_id", "provider-private-id"));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", bytes);
        MockMultipartFile valid = new MockMultipartFile("image", "product.png", "image/png", bytes.toByteArray());
        mvc.perform(multipart(path).file(valid).header("Authorization", bearer(customer))).andExpect(status().isForbidden());
        long imageId = data(mvc.perform(multipart(path).file(valid).header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.images[0].url").value("https://example.test/product.png"))
                .andExpect(jsonPath("$.data.images[0].pubID").doesNotExist())).get("images").get(0).get("id").longValue();
        when(uploader.destroy(eq("provider-private-id"), anyMap())).thenReturn(Map.of("result", "ok"));
        mvc.perform(delete(path + "/" + imageId).header("Authorization", bearer(admin))).andExpect(status().isNoContent());
        mvc.perform(get("/v1/product/" + productId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.images").isEmpty());
        when(uploader.destroy(eq("provider-id"), anyMap())).thenReturn(Map.of("result", "not found"));
        when(uploader.upload(any(), anyMap())).thenReturn(Map.of("secure_url", "http://example.test/insecure.png", "public_id", "provider-id"));
        mvc.perform(multipart(path).file(valid).header("Authorization", bearer(admin))).andExpect(status().isBadGateway());
        verify(uploader).destroy(eq("provider-id"), anyMap());
        when(uploader.destroy(eq("long-image-id"), anyMap())).thenReturn(Map.of("result", "ok"));
        when(uploader.upload(any(), anyMap())).thenReturn(Map.of("secure_url", "https://example.test/" + "x".repeat(260), "public_id", "long-image-id"));
        mvc.perform(multipart(path).file(valid).header("Authorization", bearer(admin))).andExpect(status().isBadGateway());
        verify(uploader).destroy(eq("long-image-id"), anyMap());
        when(uploader.upload(any(), anyMap())).thenThrow(new RuntimeException("provider detail"));
        mvc.perform(multipart(path).file(valid).header("Authorization", bearer(admin)))
                .andExpect(status().isBadGateway()).andExpect(jsonPath("$.message").value("External service operation failed"));
    }

    @Test
    void versionedAuthenticationUsesSameSessionPolicy() throws Exception {
        String email = unique("user") + "@example.test";
        createUser(email, Role.USER);
        var login = data(mvc.perform(json(post("/v1/auth/login"),
                Map.of("email", email, "password", "fixture password 123"), null)).andExpect(status().isOk()));
        String access = login.get("accessToken").asString();
        String refresh = login.get("refreshToken").asString();
        mvc.perform(get("/v1/user").header("Authorization", bearer(access))).andExpect(status().isOk());
        var renewed = data(mvc.perform(json(post("/v1/auth/refresh"), Map.of("token", refresh), access))
                .andExpect(status().isOk()));
        mvc.perform(get("/user").header("Authorization", bearer(access))).andExpect(status().isUnauthorized());
        mvc.perform(post("/v1/auth/logout").header("Authorization", bearer(renewed.get("accessToken").asString())))
                .andExpect(status().isNoContent());
        mvc.perform(get("/v1/user").header("Authorization", bearer(renewed.get("accessToken").asString())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void concurrentCheckoutPreservesStockAndCancellationIsRepeatable() throws Exception {
        String admin = token(Role.ADMIN);
        String first = token(Role.USER);
        String second = token(Role.USER);
        String category = unique("category");
        createCategory(admin, category);
        long product = createProduct(admin, category, "Original name", 1, 0.10);
        for (String customer : new String[]{first, second}) {
            mvc.perform(post("/v1/cart").param("productId", "" + product).param("quantity", "1")
                    .header("Authorization", bearer(customer))).andExpect(status().isOk());
            mvc.perform(post("/v1/favourite/add").param("productId", "" + product)
                    .header("Authorization", bearer(customer))).andExpect(status().isOk());
        }
        var request = Map.of("address", "123 Example Street", "phone1", "+201111111111");
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var left = pool.submit(() -> { start.await(); return mvc.perform(json(post("/v1/orders/checkout"), request, first)).andReturn().getResponse(); });
            var right = pool.submit(() -> { start.await(); return mvc.perform(json(post("/v1/orders/checkout"), request, second)).andReturn().getResponse(); });
            start.countDown();
            var a = left.get(20, TimeUnit.SECONDS);
            var b = right.get(20, TimeUnit.SECONDS);
            assertThat(java.util.List.of(a.getStatus(), b.getStatus())).containsExactlyInAnyOrder(201, 409);
            String winner = a.getStatus() == 201 ? first : second;
            String loser = a.getStatus() == 201 ? second : first;
            var order = mapper.readTree((a.getStatus() == 201 ? a : b).getContentAsString()).get("data");
            long id = order.get("id").longValue();
            assertThat(order.get("totalAmount").decimalValue()).isEqualByComparingTo("0.10");
            mvc.perform(get("/v1/cart").header("Authorization", bearer(loser)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.cartItemList[0].quantity").value(1));
            mvc.perform(get("/v1/product/" + product)).andExpect(jsonPath("$.data.stock").value(0));
            mvc.perform(json(put("/v1/product/admin/" + product), product(category, "Changed name", 0, 2.50), admin))
                    .andExpect(status().isOk());
            mvc.perform(get("/v1/orders/" + id).header("Authorization", bearer(winner)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.orderItems[0].productName").value("Original name"));
            for (int attempt = 0; attempt < 2; attempt++) {
                mvc.perform(put("/v1/orders/" + id + "/cancel").header("Authorization", bearer(winner)))
                        .andExpect(status().isNoContent());
            }
            mvc.perform(get("/v1/product/" + product)).andExpect(jsonPath("$.data.stock").value(1));
        }
    }

    @Test
    void catalogPagesUseBoundedQueries() throws Exception {
        String admin = token(Role.ADMIN);
        String category = unique("category");
        createCategory(admin, category);
        for (int index = 0; index < 12; index++) {
            createProduct(admin, category, "Product " + index, 10, 0.10);
        }
        var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        mvc.perform(get("/v1/product/category").param("categoryName", category).param("size", "10"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items.length()").value(10));
        assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(6);
    }

    @Test
    void lastCouponUsageIsAllocatedOnceAndMoneyRemainsExact() throws Exception {
        String admin = token(Role.ADMIN);
        String first = token(Role.USER);
        String second = token(Role.USER);
        String category = unique("category");
        createCategory(admin, category);
        long product = createProduct(admin, category, "Decimal product", 3, 0.10);
        long otherProduct = createProduct(admin, category, "Other decimal product", 3, 0.10);
        String coupon = "SAVE" + UUID.randomUUID().toString().substring(0, 8);
        long couponId = data(mvc.perform(json(post("/v1/admin/coupon"), Map.of("code", coupon,
                "discountType", "PERCENTAGE", "discountValue", 10, "expiryDate", LocalDate.now().plusDays(7).toString(),
                "minOrderValue", 0, "maxUsage", 1), admin)).andExpect(status().isCreated())).get("id").longValue();
        mvc.perform(post("/v1/cart").param("productId", "" + product).param("quantity", "3")
                .header("Authorization", bearer(first))).andExpect(status().isOk());
        mvc.perform(post("/v1/cart").param("productId", "" + otherProduct).param("quantity", "3")
                .header("Authorization", bearer(second))).andExpect(status().isOk());
        var request = Map.of("address", "123 Example Street", "phone1", "+201111111111", "couponCode", coupon);
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var left = pool.submit(() -> { start.await(); return mvc.perform(json(post("/v1/orders/checkout"), request, first)).andReturn().getResponse(); });
            var right = pool.submit(() -> { start.await(); return mvc.perform(json(post("/v1/orders/checkout"), request, second)).andReturn().getResponse(); });
            start.countDown();
            var a = left.get(20, TimeUnit.SECONDS);
            var b = right.get(20, TimeUnit.SECONDS);
            assertThat(java.util.List.of(a.getStatus(), b.getStatus())).containsExactlyInAnyOrder(201, 409);
            var order = mapper.readTree((a.getStatus() == 201 ? a : b).getContentAsString()).get("data");
            assertThat(order.get("totalAmount").decimalValue()).isEqualByComparingTo("0.27");
            assertThat(order.get("discountAmount").decimalValue()).isEqualByComparingTo("0.03");
            mvc.perform(get("/v1/product/" + (a.getStatus() == 201 ? product : otherProduct))).andExpect(jsonPath("$.data.stock").value(0));
            mvc.perform(get("/v1/product/" + (a.getStatus() == 201 ? otherProduct : product))).andExpect(jsonPath("$.data.stock").value(3));
            mvc.perform(get("/v1/admin/coupon/" + couponId).header("Authorization", bearer(admin)))
                    .andExpect(jsonPath("$.data.usedCount").value(1));
        }
    }

    @Test
    void userAuditTimestampsAndVersionAreMaintained() {
        User user = createUser(unique("audit") + "@example.test", Role.USER);
        assertThat(user.getCreatedAt()).isNotNull();
        assertThat(user.getUpdatedAt()).isEqualTo(user.getCreatedAt());
        var initialVersion = user.getVersion();
        user.setUsername("Updated name");
        User updated = users.saveAndFlush(user);
        assertThat(updated.getCreatedAt()).isCloseTo(user.getCreatedAt(), within(1, java.time.temporal.ChronoUnit.SECONDS));
        assertThat(updated.getUpdatedAt()).isAfterOrEqualTo(updated.getCreatedAt());
        assertThat(updated.getVersion()).isGreaterThan(initialVersion);
    }

    @Test
    void checkoutReplayPaymentFulfillmentAndInventoryReconcile() throws Exception {
        String admin = token(Role.ADMIN);
        String customer = token(Role.USER);
        String other = token(Role.USER);
        String category = unique("category");
        createCategory(admin, category);
        long product = createProduct(admin, category, "Unique workflow product", 3, 12.50);
        mvc.perform(post("/v1/cart").param("productId", "" + product).param("quantity", "2")
                .header("Authorization", bearer(customer))).andExpect(status().isOk());
        mvc.perform(post("/v1/cart").param("productId", "" + product).param("quantity", "2")
                .header("Authorization", bearer(customer))).andExpect(status().isConflict());
        var request = Map.of("address", "123 Example Street", "phone1", "+201111111111");
        long id;
        CountDownLatch checkoutStart = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> { checkoutStart.await(); return mvc.perform(json(post("/v1/orders/checkout"), request, customer).header("Idempotency-Key", "checkout-1")).andReturn().getResponse(); });
            var b = pool.submit(() -> { checkoutStart.await(); return mvc.perform(json(post("/v1/orders/checkout"), request, customer).header("Idempotency-Key", "checkout-1")).andReturn().getResponse(); });
            checkoutStart.countDown();
            var first = a.get(20, TimeUnit.SECONDS);
            var second = b.get(20, TimeUnit.SECONDS);
            assertThat(first.getStatus()).isEqualTo(201);
            assertThat(second.getStatus()).isEqualTo(201);
            id = mapper.readTree(first.getContentAsString()).get("data").get("id").longValue();
            assertThat(mapper.readTree(second.getContentAsString()).get("data").get("id").longValue()).isEqualTo(id);
        }
        mvc.perform(json(post("/v1/orders/checkout"), Map.of("address", "Other Street", "phone1", "+201111111111"), customer)
                .header("Idempotency-Key", "checkout-1")).andExpect(status().isConflict());
        mvc.perform(json(post("/v1/orders/checkout"), request, customer).header("Idempotency-Key", "checkout-1"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.id").value(id));
        mvc.perform(get("/v1/orders").header("Authorization", bearer(customer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].id").value(id));
        mvc.perform(get("/v1/orders").header("Authorization", bearer(other)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items").isEmpty());
        mvc.perform(post("/v1/payment/cod").param("orderId", "" + id).header("Authorization", bearer(customer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PENDING"));
        mvc.perform(json(put("/v1/orders/admin/" + id + "/status"), Map.of("status", "PROCESSING"), customer))
                .andExpect(status().isForbidden());
        mvc.perform(json(put("/v1/orders/admin/" + id + "/status"), Map.of("status", "PROCESSING"), admin))
                .andExpect(status().isOk());
        mvc.perform(json(put("/v1/orders/admin/" + id + "/status"), Map.of("status", "DELIVERED"), admin))
                .andExpect(status().isConflict());
        mvc.perform(json(put("/v1/orders/admin/" + id + "/status"), Map.of("status", "SHIPPED", "trackingNumber", "TRACK-1"), admin))
                .andExpect(status().isOk());
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(post("/v1/payment/admin/cod/collect").param("orderId", "" + id).header("Authorization", bearer(admin)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PAID"));
        }
        mvc.perform(json(put("/v1/orders/admin/" + id + "/status"), Map.of("status", "DELIVERED"), admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.trackingNumber").value("TRACK-1"));
        mvc.perform(get("/v1/product/admin/inventory/" + product + "/reconcile").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.consistent").value(true))
                .andExpect(jsonPath("$.data.stock").value(1));
        mvc.perform(put("/v1/orders/admin/" + id + "/return").header("Authorization", bearer(admin)))
                .andExpect(status().isConflict());
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(put("/v1/orders/admin/" + id + "/return").param("cashRefundConfirmed", "true").header("Authorization", bearer(admin)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.orderStatus").value("RETURNED"));
        }
        mvc.perform(get("/v1/product/admin/inventory/" + product + "/reconcile").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.stock").value(3)).andExpect(jsonPath("$.data.consistent").value(true));
        mvc.perform(get("/v1/product/search").param("term", "Unique workflow product"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].sku").isNotEmpty());
    }

    @Test
    void customerAddressesAreOwnerScopedAndProfilesCanBeUpdated() throws Exception {
        String customer = token(Role.USER);
        String other = token(Role.USER);
        String admin = token(Role.ADMIN);
        var address = Map.of("label", "Home", "address", "123 Example Street", "phone", "+201111111111");
        long id = data(mvc.perform(json(post("/v1/user/addresses"), address, customer)).andExpect(status().isCreated())).get("id").longValue();
        mvc.perform(json(put("/v1/user/addresses/" + id), address, other)).andExpect(status().isNotFound());
        mvc.perform(get("/v1/user/addresses").header("Authorization", bearer(other)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(json(put("/v1/user"), Map.of("username", "Updated profile"), customer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.username").value("Updated profile"));
        long customerId = data(mvc.perform(get("/v1/user").header("Authorization", bearer(customer))).andExpect(status().isOk())).get("id").longValue();
        mvc.perform(put("/v1/admin/customers/" + customerId + "/active").param("active", "false").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.active").value(false));
        mvc.perform(get("/v1/user").header("Authorization", bearer(customer))).andExpect(status().isUnauthorized());
    }

    @Test
    void demoPaymentAndCouponCancellationAreIdempotent() throws Exception {
        String admin = token(Role.ADMIN);
        String customer = token(Role.USER);
        String category = unique("category");
        createCategory(admin, category);
        long product = createProduct(admin, category, "Demo product", 3, 10.00);
        String code = "SAVE" + UUID.randomUUID().toString().substring(0, 8);
        long coupon = data(mvc.perform(json(post("/v1/admin/coupon"), Map.of("code", code, "discountType", "FIXED", "discountValue", 5,
                "expiryDate", LocalDate.now().plusDays(7).toString(), "minOrderValue", 0, "maxUsage", 3), admin))
                .andExpect(status().isCreated())).get("id").longValue();
        mvc.perform(get("/v1/coupon/validate").param("code", code).param("subtotal", "20.00").header("Authorization", bearer(customer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(15));
        mvc.perform(post("/v1/cart").param("productId", "" + product).param("quantity", "2").header("Authorization", bearer(customer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totals.EGP").value(20));
        long id = data(mvc.perform(json(post("/v1/orders/checkout"), Map.of("address", "123 Example Street", "phone1", "+201111111111", "couponCode", code), customer))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.totalAmount").value(15))).get("id").longValue();
        mvc.perform(json(put("/v1/orders/" + id + "/update"), Map.of("couponCode", ""), customer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalAmount").value(20));
        mvc.perform(json(put("/v1/orders/" + id + "/update"), Map.of("couponCode", code), customer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalAmount").value(15));
        mvc.perform(post("/v1/payment/test").param("orderId", "" + id).header("Authorization", bearer(customer))).andExpect(status().isOk());
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(post("/v1/payment/test/confirm").param("orderId", "" + id).header("Authorization", bearer(customer)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PAID"));
        }
        mvc.perform(get("/v1/payment/admin/" + id + "/reconcile").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.consistent").value(true));
        mvc.perform(json(put("/v1/orders/" + id + "/update"), Map.of("address", "Other address"), customer)).andExpect(status().isConflict());
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> { start.await(); return mvc.perform(put("/v1/orders/" + id + "/cancel").header("Authorization", bearer(customer))).andReturn().getResponse().getStatus(); });
            var b = pool.submit(() -> { start.await(); return mvc.perform(put("/v1/orders/" + id + "/cancel").header("Authorization", bearer(customer))).andReturn().getResponse().getStatus(); });
            start.countDown();
            assertThat(a.get(20, TimeUnit.SECONDS)).isEqualTo(204);
            assertThat(b.get(20, TimeUnit.SECONDS)).isEqualTo(204);
        }
        mvc.perform(get("/v1/payment/" + id).header("Authorization", bearer(customer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("REFUNDED"));
        mvc.perform(get("/v1/admin/coupon/" + coupon).header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.usedCount").value(0));
        mvc.perform(get("/v1/product/admin/inventory/" + product + "/reconcile").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.stock").value(3)).andExpect(jsonPath("$.data.consistent").value(true));
    }

    @Test
    void failedImageCleanupCanBeRetriedWithoutRestoringDeletedImage() throws Exception {
        String admin = token(Role.ADMIN);
        String category = unique("category");
        createCategory(admin, category);
        long product = createProduct(admin, category, "Cleanup fixture", 2, 10);
        Uploader uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(), anyMap())).thenReturn(Map.of("secure_url", "https://example.test/cleanup.png", "public_id", "cleanup-id"));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", bytes);
        MockMultipartFile image = new MockMultipartFile("image", "cleanup.png", "image/png", bytes.toByteArray());
        String path = "/v1/product/admin/img/" + product;
        long imageId = data(mvc.perform(multipart(path).file(image).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())).get("images").get(0).get("id").longValue();
        when(uploader.destroy(eq("cleanup-id"), anyMap())).thenThrow(new RuntimeException("provider unavailable"));
        mvc.perform(delete(path + "/" + imageId).header("Authorization", bearer(admin))).andExpect(status().isNoContent());
        mvc.perform(get("/v1/product/" + product)).andExpect(status().isOk()).andExpect(jsonPath("$.data.images").isEmpty());
        when(uploader.destroy(eq("cleanup-id"), anyMap())).thenReturn(Map.of("result", "ok"));
        mvc.perform(post("/v1/product/admin/images/cleanup").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(0));
        verify(uploader, times(2)).destroy(eq("cleanup-id"), anyMap());
    }

    @Test
    void notificationOutboxIsAtomicOwnerScopedAndSafeUnderConcurrentDelivery() throws Exception {
        worker.dispatch();
        String admin = token(Role.ADMIN);
        String customer = token(Role.USER);
        String other = token(Role.USER);
        long customerId = data(mvc.perform(get("/v1/user").header("Authorization", bearer(customer))).andExpect(status().isOk())).get("id").longValue();
        long orderId = createNotificationOrder(admin, customer, "EGP");
        Long eventId = jdbc.queryForObject("SELECT id FROM notification_outbox WHERE order_id=? AND event_type='ORDER_CREATED'", Long.class, orderId);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM customer_notification WHERE outbox_id=?", Long.class, eventId)).isZero();
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(worker::dispatch);
            var second = pool.submit(worker::dispatch);
            first.get(20, TimeUnit.SECONDS);
            second.get(20, TimeUnit.SECONDS);
        }
        var page = data(mvc.perform(get("/v1/notifications").header("Authorization", bearer(customer))).andExpect(status().isOk()));
        long notificationId = page.get("items").get(0).get("id").longValue();
        assertThat(page.get("totalElements").longValue()).isEqualTo(1);
        mvc.perform(get("/v1/notifications/unread-count").header("Authorization", bearer(customer))).andExpect(jsonPath("$.data").value(1));
        mvc.perform(put("/v1/notifications/" + notificationId + "/read").header("Authorization", bearer(other))).andExpect(status().isNotFound());
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(put("/v1/notifications/" + notificationId + "/read").header("Authorization", bearer(customer))).andExpect(status().isNoContent());
        }
        mvc.perform(get("/v1/notifications/unread-count").header("Authorization", bearer(customer))).andExpect(jsonPath("$.data").value(0));
        mvc.perform(get("/v1/admin/audit").param("resourceType", "ORDER").param("resourceId", "" + orderId).header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].action").value("ORDER_CREATED"))
                .andExpect(jsonPath("$.data.items[0].actorId").value(customerId));
        mvc.perform(get("/v1/admin/audit").header("Authorization", bearer(customer))).andExpect(status().isForbidden());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () -> new TransactionTemplate(transactions).executeWithoutResult(status -> {
            outbox.publish(customerId, orderId, NotificationType.ORDER_PROCESSING);
            throw new IllegalStateException("fixture rollback");
        }));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notification_outbox WHERE order_id=? AND event_type='ORDER_PROCESSING'", Long.class, orderId)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM audit_entry WHERE resource_id=? AND action='ORDER_PROCESSING'", Long.class, orderId)).isZero();
    }

    @Test
    void notificationRetryDeadLetterAndLeaseRecoveryAreSafe() throws Exception {
        worker.dispatch();
        String admin = token(Role.ADMIN);
        String customer = token(Role.USER);
        long orderId = createNotificationOrder(admin, customer, "EGP");
        Long eventId = jdbc.queryForObject("SELECT id FROM notification_outbox WHERE order_id=? AND event_type='ORDER_CREATED'", Long.class, orderId);
        NotificationDelivery deliveryTarget = AopTestUtils.getUltimateTargetObject(delivery);
        doThrow(new IllegalStateException("fixture failure")).when(deliveryTarget).deliver(argThat(event -> event != null && event.getId().equals(eventId)));
        for (int attempt = 1; attempt <= 5; attempt++) {
            worker.dispatch();
            assertThat(jdbc.queryForObject("SELECT attempts FROM notification_outbox WHERE id=?", Integer.class, eventId)).isEqualTo(attempt);
            assertThat(jdbc.queryForObject("SELECT status FROM notification_outbox WHERE id=?", String.class, eventId)).isEqualTo(attempt == 5 ? "DEAD" : "PENDING");
            if (attempt < 5) {
                assertThat(jdbc.queryForObject("SELECT next_attempt_at>UTC_TIMESTAMP(6) FROM notification_outbox WHERE id=?", Boolean.class, eventId)).isTrue();
                jdbc.update("UPDATE notification_outbox SET next_attempt_at=UTC_TIMESTAMP(6)-INTERVAL 1 SECOND WHERE id=?", eventId);
            }
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM customer_notification WHERE outbox_id=?", Long.class, eventId)).isZero();
        mvc.perform(get("/v1/admin/notifications").param("status", "DEAD").header("Authorization", bearer(admin))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[?(@.id == " + eventId + ")]").isNotEmpty());
        mvc.perform(post("/v1/admin/notifications/" + eventId + "/retry").header("Authorization", bearer(customer))).andExpect(status().isForbidden());
        mvc.perform(post("/v1/admin/notifications/" + eventId + "/retry").header("Authorization", bearer(admin))).andExpect(status().isOk());
        doCallRealMethod().when(deliveryTarget).deliver(any());
        var expired = outbox.claim().orElseThrow();
        assertThat(expired.id()).isEqualTo(eventId);
        jdbc.update("UPDATE notification_outbox SET lease_until=UTC_TIMESTAMP(6)-INTERVAL 1 SECOND WHERE id=?", eventId);
        var recovered = outbox.claim().orElseThrow();
        assertThat(recovered.id()).isEqualTo(eventId);
        assertThat(recovered.token()).isNotEqualTo(expired.token());
        assertThat(outbox.deliver(expired)).isFalse();
        assertThat(outbox.deliver(recovered)).isTrue();
        assertThat(outbox.deliver(recovered)).isFalse();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM customer_notification WHERE outbox_id=?", Long.class, eventId)).isEqualTo(1);
        mvc.perform(post("/v1/admin/notifications/" + eventId + "/retry").header("Authorization", bearer(admin))).andExpect(status().isConflict());
    }

    @Test
    void administrativeReportsSeparateCurrenciesAndRecordRefunds() throws Exception {
        String admin = token(Role.ADMIN);
        String customer = token(Role.USER);
        long orderId = createNotificationOrder(admin, customer, "USD");
        mvc.perform(post("/v1/payment/test").param("orderId", "" + orderId).header("Authorization", bearer(customer))).andExpect(status().isOk());
        mvc.perform(post("/v1/payment/test/confirm").param("orderId", "" + orderId).header("Authorization", bearer(customer))).andExpect(status().isOk());
        String from = LocalDate.now(ZoneOffset.UTC).toString();
        String to = LocalDate.now(ZoneOffset.UTC).plusDays(1).toString();
        mvc.perform(get("/v1/admin/reports/commerce").param("from", from).param("to", to).header("Authorization", bearer(customer)))
                .andExpect(status().isForbidden());
        var report = data(mvc.perform(get("/v1/admin/reports/commerce").param("from", from).param("to", to).header("Authorization", bearer(admin))).andExpect(status().isOk()));
        var usd = report.get("payments").valueStream().filter(row -> row.get("currency").asString().equals("USD")).findFirst().orElseThrow();
        assertThat(usd.get("settled").decimalValue()).isEqualByComparingTo("12.34");
        assertThat(usd.get("refunded").decimalValue()).isEqualByComparingTo("0.00");
        assertThat(report.get("topProducts").valueStream().anyMatch(row -> row.get("currency").asString().equals("USD") && row.get("units").longValue() == 1)).isTrue();
        mvc.perform(put("/v1/orders/" + orderId + "/cancel").header("Authorization", bearer(customer))).andExpect(status().isNoContent());
        report = data(mvc.perform(get("/v1/admin/reports/commerce").param("from", from).param("to", to).header("Authorization", bearer(admin))).andExpect(status().isOk()));
        usd = report.get("payments").valueStream().filter(row -> row.get("currency").asString().equals("USD")).findFirst().orElseThrow();
        assertThat(usd.get("refunded").decimalValue()).isEqualByComparingTo("12.34");
        assertThat(usd.get("net").decimalValue()).isEqualByComparingTo("0.00");
        assertThat(report.get("topProducts").valueStream().noneMatch(row -> row.get("currency").asString().equals("USD"))).isTrue();
        mvc.perform(get("/v1/admin/reports/commerce").param("from", from).param("to", from).header("Authorization", bearer(admin))).andExpect(status().isBadRequest());
    }

    private long createNotificationOrder(String admin, String customer, String currency) throws Exception {
        String category = unique("category");
        createCategory(admin, category);
        var request = new java.util.HashMap<>(product(category, "Notification fixture", 3, 12.34));
        request.put("currency", currency);
        long productId = data(mvc.perform(json(post("/v1/product/admin"), request, admin)).andExpect(status().isCreated())).get("id").longValue();
        mvc.perform(post("/v1/cart").param("productId", "" + productId).param("quantity", "1").header("Authorization", bearer(customer))).andExpect(status().isOk());
        return data(mvc.perform(json(post("/v1/orders/checkout"), Map.of("address", "123 Example Street", "phone1", "+201111111111"), customer))
                .andExpect(status().isCreated())).get("id").longValue();
    }

    @Test
    void concurrentFirstCartAndWishlistMutationsUseUniqueOwnerRows() throws Exception {
        String admin = token(Role.ADMIN);
        String customer = token(Role.USER);
        long customerId = data(mvc.perform(get("/v1/user").header("Authorization", bearer(customer))).andExpect(status().isOk())).get("id").longValue();
        String category = unique("category");
        createCategory(admin, category);
        long product = createProduct(admin, category, "Concurrent cart", 5, 10);
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> { start.await(); return mvc.perform(post("/v1/cart").param("productId", "" + product).param("quantity", "1").header("Authorization", bearer(customer))).andReturn().getResponse().getStatus(); });
            var second = pool.submit(() -> { start.await(); return mvc.perform(post("/v1/cart").param("productId", "" + product).param("quantity", "1").header("Authorization", bearer(customer))).andReturn().getResponse().getStatus(); });
            start.countDown();
            assertThat(first.get(20, TimeUnit.SECONDS)).isEqualTo(200);
            assertThat(second.get(20, TimeUnit.SECONDS)).isEqualTo(200);
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM cart WHERE user_id=?", Long.class, customerId)).isEqualTo(1);
        mvc.perform(get("/v1/cart").header("Authorization", bearer(customer))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cartItemList.length()").value(1)).andExpect(jsonPath("$.data.cartItemList[0].quantity").value(2));
        CountDownLatch favouriteStart = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> { favouriteStart.await(); return mvc.perform(post("/v1/favourite/add").param("productId", "" + product).header("Authorization", bearer(customer))).andReturn().getResponse().getStatus(); });
            var second = pool.submit(() -> { favouriteStart.await(); return mvc.perform(post("/v1/favourite/add").param("productId", "" + product).header("Authorization", bearer(customer))).andReturn().getResponse().getStatus(); });
            favouriteStart.countDown();
            assertThat(java.util.List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS))).containsExactlyInAnyOrder(200, 409);
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM fav_list WHERE user_id=?", Long.class, customerId)).isEqualTo(1);
        mvc.perform(get("/v1/favourite").header("Authorization", bearer(customer))).andExpect(status().isOk()).andExpect(jsonPath("$.data.products.length()").value(1));
        mvc.perform(post("/v1/favourite/remove").param("productId", "" + product).header("Authorization", bearer(customer))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.products").isEmpty());
        mvc.perform(post("/v1/cart/remove").param("productId", "" + product).header("Authorization", bearer(customer))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cartItemList").isEmpty());
        mvc.perform(post("/v1/cart/clear").header("Authorization", bearer(customer))).andExpect(status().isOk());
    }

    @Test
    void checkoutRejectsEmptyMixedCurrencyAndUnavailableCartWithoutPartialStockChanges() throws Exception {
        String admin = token(Role.ADMIN);
        String customer = token(Role.USER);
        String category = unique("category");
        createCategory(admin, category);
        long first = createProduct(admin, category, "Local currency", 5, 10);
        var usd = new java.util.HashMap<>(product(category, "Foreign currency", 5, 12));
        usd.put("currency", "USD");
        long second = data(mvc.perform(json(post("/v1/product/admin"), usd, admin)).andExpect(status().isCreated())).get("id").longValue();
        var checkout = Map.of("address", "123 Example Street", "phone1", "+201111111111");
        mvc.perform(json(post("/v1/orders/checkout"), checkout, customer)).andExpect(status().isConflict());
        for (long product : new long[]{first, second}) {
            mvc.perform(post("/v1/cart").param("productId", "" + product).param("quantity", "2").header("Authorization", bearer(customer))).andExpect(status().isOk());
        }
        mvc.perform(json(post("/v1/orders/checkout"), checkout, customer)).andExpect(status().isConflict());
        mvc.perform(get("/v1/product/admin/inventory/" + first + "/reconcile").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.stock").value(5)).andExpect(jsonPath("$.data.consistent").value(true));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM inventory_movement WHERE product_id=? AND reason='CHECKOUT'", Long.class, first)).isZero();
        mvc.perform(post("/v1/cart/remove").param("productId", "" + second).header("Authorization", bearer(customer))).andExpect(status().isOk());
        var unavailable = new java.util.HashMap<>(product(category, "Local currency", 5, 10));
        unavailable.put("isAvailable", false);
        mvc.perform(json(put("/v1/product/admin/" + first), unavailable, admin)).andExpect(status().isOk());
        mvc.perform(json(post("/v1/orders/checkout"), checkout, customer)).andExpect(status().isConflict());
        mvc.perform(get("/v1/orders").header("Authorization", bearer(customer))).andExpect(status().isOk()).andExpect(jsonPath("$.data.items").isEmpty());
        mvc.perform(get("/v1/cart").header("Authorization", bearer(customer))).andExpect(status().isOk()).andExpect(jsonPath("$.data.cartItemList[0].quantity").value(2));
    }

    @Test
    void catalogAdministrationProtectsReferencesUniqueIdentifiersAndMissingResources() throws Exception {
        String admin = token(Role.ADMIN);
        String customer = token(Role.USER);
        String category = unique("category");
        long categoryId = createCategory(admin, category);
        String sku = unique("sku");
        String slug = unique("slug");
        var payload = new java.util.HashMap<>(product(category, "Catalog fixture", 3, 10));
        payload.put("sku", sku);
        payload.put("slug", slug);
        long productId = data(mvc.perform(json(post("/v1/product/admin"), payload, admin)).andExpect(status().isCreated())).get("id").longValue();
        mvc.perform(get("/v1/product/slug/" + slug)).andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(productId));
        mvc.perform(json(post("/v1/product/admin"), payload, admin)).andExpect(status().isConflict());
        mvc.perform(delete("/v1/categories/admin/" + categoryId).header("Authorization", bearer(admin))).andExpect(status().isConflict());
        mvc.perform(post("/v1/favourite/add").param("productId", "" + productId).header("Authorization", bearer(customer))).andExpect(status().isOk());
        mvc.perform(delete("/v1/product/admin/" + productId).header("Authorization", bearer(admin))).andExpect(status().isConflict());
        mvc.perform(post("/v1/favourite/remove").param("productId", "" + productId).header("Authorization", bearer(customer))).andExpect(status().isOk());
        mvc.perform(get("/v1/product/admin/inventory/low-stock").param("threshold", "3").header("Authorization", bearer(admin))).andExpect(status().isOk());
        mvc.perform(get("/v1/product/admin/inventory/" + productId + "/movements").header("Authorization", bearer(admin))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].reason").value("INITIAL"));
        mvc.perform(delete("/v1/product/admin/" + productId).header("Authorization", bearer(admin))).andExpect(status().isNoContent());
        mvc.perform(json(put("/v1/categories/admin/" + categoryId), Map.of("name", category + "-edited"), admin)).andExpect(status().isOk());
        mvc.perform(get("/v1/categories/" + categoryId)).andExpect(status().isOk()).andExpect(jsonPath("$.data.name").value(category + "-edited"));
        mvc.perform(delete("/v1/categories/admin/" + categoryId).header("Authorization", bearer(admin))).andExpect(status().isNoContent());
        mvc.perform(get("/v1/categories/" + categoryId)).andExpect(status().isNotFound());
        mvc.perform(get("/v1/product/slug/" + slug)).andExpect(status().isNotFound());
    }

    @Test
    void checkoutCorsPreflightAllowsIdempotencyHeader() throws Exception {
        mvc.perform(options("/v1/orders/checkout").header("Origin", "https://store.example.test")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "Authorization, Content-Type, Idempotency-Key"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", "https://store.example.test"))
                .andExpect(header().string("Access-Control-Allow-Headers", org.hamcrest.Matchers.containsStringIgnoringCase("Idempotency-Key")));
    }

    @Test
    void healthProbesAreSafeAndMetricsRequireAdministrator() throws Exception {
        String admin = token(Role.ADMIN);
        String customer = token(Role.USER);
        for (String path : new String[]{"/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness"}) {
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"))
                    .andExpect(jsonPath("$.components").doesNotExist());
        }
        mvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/metrics").header("Authorization", bearer(customer))).andExpect(status().isForbidden());
        mvc.perform(get("/actuator/metrics").header("Authorization", bearer(admin))).andExpect(status().isOk())
                .andExpect(jsonPath("$.names").isArray());
        mvc.perform(get("/actuator/env").header("Authorization", bearer(admin))).andExpect(status().isForbidden());
    }

    @Test
    void developmentSeedIsRepeatableAndRefusesOtherSchemas() {
        var seed = new DevelopmentSeed(jdbc, encoder, "ecommerce_phase1_test", "fixture admin password", "fixture customer password");
        new TransactionTemplate(transactions).executeWithoutResult(status -> seed.run(null));
        new TransactionTemplate(transactions).executeWithoutResult(status -> seed.run(null));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM user WHERE email IN ('demo.admin@example.test','demo.customer@example.test')", Long.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE sku IN ('DEMO-BOOK-001','DEMO-BOOK-002')", Long.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM inventory_movement m JOIN product p ON p.id=m.product_id WHERE p.sku='DEMO-BOOK-001' AND m.reason='INITIAL'", Long.class)).isEqualTo(1);
        assertThat(encoder.matches("fixture admin password", jdbc.queryForObject("SELECT password FROM user WHERE email='demo.admin@example.test'", String.class))).isTrue();
        var wrong = new DevelopmentSeed(jdbc, encoder, "production", "fixture admin password", "fixture customer password");
        assertThatThrownBy(() -> wrong.run(null)).isInstanceOf(IllegalStateException.class);
    }

    private long createCategory(String admin, String name) throws Exception {
        return data(mvc.perform(json(post("/v1/categories/admin"), Map.of("name", name), admin))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))).get("id").longValue();
    }

    private long createProduct(String admin, String category, String name, int stock, double price) throws Exception {
        return data(mvc.perform(json(post("/v1/product/admin"), product(category, name, stock, price), admin))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))).get("id").longValue();
    }

    private Map<String, Object> product(String category, String name, int stock, double price) {
        return Map.of("name", name, "description", "fixture", "stock", stock, "price", price,
                "currency", "EGP", "isAvailable", true, "categoryDto", Map.of("name", category));
    }

    private User createUser(String email, Role role) {
        User user = new User();
        user.setEmail(email);
        user.setUsername("Fixture user");
        user.setPassword(encoder.encode("fixture password 123"));
        user.setRole(role);
        user.setIsVerified(true);
        return users.saveAndFlush(user);
    }

    private String token(Role role) {
        User user = createUser(unique("user") + "@example.test", role);
        return sessions.create(user.getId(), user.getPassword()).accessToken();
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Map<String, ?> value, String token) {
        request.contentType("application/json").content(mapper.writeValueAsString(value));
        if (token != null) {
            request.header("Authorization", bearer(token));
        }
        return request;
    }

    private JsonNode data(ResultActions result) throws Exception {
        return mapper.readTree(result.andReturn().getResponse().getContentAsString()).get("data");
    }

    private String bearer(String access) {
        return "Bearer " + access;
    }

    private String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }
}
