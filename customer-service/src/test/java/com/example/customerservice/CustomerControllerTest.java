package com.example.customerservice;

import com.example.customerservice.dto.CustomerRequestDTO;
import com.example.customerservice.dto.LoginRequestDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("GET /api/v1/customers/{id} - Trả về 404 ApiResponseError khi ID không tồn tại (Ví dụ ID 99)")
    void testGetCustomerNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/customers/99")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp", notNullValue()))
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.error", is("Not Found")))
                .andExpect(jsonPath("$.message", is("Khách hàng với ID 99 không tồn tại!")));
    }

    @Test
    @DisplayName("POST /api/v1/customers/register - Đăng ký thành công và không trả về mật khẩu")
    void testRegisterCustomerSuccess() throws Exception {
        CustomerRequestDTO request = CustomerRequestDTO.builder()
                .fullName("Pham Van D")
                .email("phamvand@example.com")
                .password("mypassword123")
                .build();

        mockMvc.perform(post("/api/v1/customers/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.fullName", is("Pham Van D")))
                .andExpect(jsonPath("$.email", is("phamvand@example.com")))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("PUT /api/v1/customers/login - Đăng nhập thành công với tài khoản đã tạo")
    void testLoginSuccess() throws Exception {
        LoginRequestDTO request = LoginRequestDTO.builder()
                .email("nguyenvana@example.com")
                .password("secret123")
                .build();

        mockMvc.perform(put("/api/v1/customers/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", is("nguyenvana@example.com")))
                .andExpect(jsonPath("$.fullName", is("Nguyen Van A")));
    }

    @Test
    @DisplayName("PUT /api/v1/customers/login - Sai mật khẩu trả về 400 ApiResponseError với thông điệp 'email or password incorrect'")
    void testLoginFailWrongPassword() throws Exception {
        LoginRequestDTO request = LoginRequestDTO.builder()
                .email("nguyenvana@example.com")
                .password("wrongpassword")
                .build();

        mockMvc.perform(put("/api/v1/customers/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.message", is("email or password incorrect")));
    }
}
