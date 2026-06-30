package security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.Key;

/**
 * JWT Filter đã được sửa lỗi.
 *
 * ❌ Lỗi cũ: JwtException không được bắt → bubble up thành HTTP 500.
 * ✅ Fix:
 *   - Bắt JwtException trong Filter và gọi response.sendError(401)
 *     để Spring Security chuyển sang AuthenticationEntryPoint xử lý tập trung.
 *   - Không nuốt exception bằng cách trả về response trực tiếp trong Filter
 *     (tránh bypass AuthenticationEntryPoint).
 *
 * Tại sao không chỉ dùng try-catch đơn thuần trả về 401 trong Filter?
 * → Xem giải thích chi tiết trong README.md (Phần 2 - Root Cause Analysis).
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    // ✅ Fix bảo mật: SECRET_KEY không hardcode, đọc từ config/environment
    private final Key signingKey;
    private final UserDetailsService userDetailsService;

    public JwtAuthenticationFilter(String secretKey, UserDetailsService userDetailsService) {
        this.signingKey = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        try {
            String username = Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody()
                    .getSubject();

            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(
                                userDetails, null, userDetails.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }

        } catch (ExpiredJwtException e) {
            // Token hết hạn → báo cho EntryPoint xử lý, trả về 401 JSON chuẩn
            request.setAttribute("jwt_error", "Token đã hết hạn.");
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token expired");
            return;

        } catch (JwtException e) {
            // Token sai chữ ký hoặc không hợp lệ → tương tự
            request.setAttribute("jwt_error", "Token không hợp lệ hoặc sai chữ ký.");
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid token");
            return;
        }

        filterChain.doFilter(request, response);
    }
}