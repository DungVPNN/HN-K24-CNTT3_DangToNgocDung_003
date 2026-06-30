package security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Điểm xử lý lỗi xác thực TẬP TRUNG ở tầng cao nhất của Spring Security.
 *
 * Đây là lý do KHÔNG chỉ dùng try-catch trong Filter:
 *
 * 1. [Tập trung] AuthenticationEntryPoint là một điểm duy nhất xử lý MỌI lỗi
 *    401 trong toàn bộ ứng dụng. Try-catch trong Filter chỉ xử lý được lỗi JWT,
 *    còn các lỗi xác thực khác (session hết hạn, thiếu token, v.v.) sẽ
 *    cho ra format khác nhau → client phải xử lý nhiều format.
 *
 * 2. [Nhất quán] Mọi lỗi 401 đều trả về cùng JSON format:
 *    {"error": "UNAUTHORIZED", "message": "..."}
 *    Nếu dùng try-catch phân tán ở nhiều Filter, format có thể bị khác nhau.
 *
 * 3. [Bảo mật] Dùng response.sendError() trong Filter → Spring Security
 *    vẫn kiểm soát luồng, không bị bypass. Try-catch viết thẳng vào
 *    response có thể vi phạm lifecycle của Spring Security filter chain.
 *
 * 4. [Maintainability] Muốn thêm logging, rate-limiting, hay alert khi
 *    có nhiều token lỗi → chỉ sửa 1 class này, không phải sửa từng Filter.
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {

        // Lấy message chi tiết nếu Filter đã set (vd: "Token đã hết hạn.")
        String jwtError = (String) request.getAttribute("jwt_error");
        String message = (jwtError != null) ? jwtError : authException.getMessage();

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, String> body = new HashMap<>();
        body.put("error", "UNAUTHORIZED");
        body.put("message", message);

        objectMapper.writeValue(response.getWriter(), body);
    }
}