import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;

/** Thêm header bảo mật cho mọi phản hồi của Tomcat. Được biên dịch trong Dockerfile. */
public class SecurityHeadersFilter implements Filter {
    // Chỉ nạp script và form của chính trang. Ảnh cho phép https, form được chuyển sang VNPay sandbox.
    private static final String CSP = "default-src 'self'; img-src 'self' https: data:; "
            + "style-src 'self' 'unsafe-inline'; script-src 'self'; object-src 'none'; base-uri 'self'; "
            + "frame-ancestors 'none'; form-action 'self' https://sandbox.vnpayment.vn";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletResponse http = (HttpServletResponse) response;
        boolean secure = request.isSecure();
        addHeaders(http, secure);
        // Ứng dụng gọi reset() khi trả lỗi, việc này xóa header nên phải gắn lại.
        chain.doFilter(request, new HttpServletResponseWrapper(http) {
            @Override
            public void reset() {
                super.reset();
                addHeaders(this, secure);
            }
        });
    }

    private static void addHeaders(HttpServletResponse http, boolean secure) {
        if (secure) {
            http.setHeader("Strict-Transport-Security", "max-age=31536000");
        }
        http.setHeader("Content-Security-Policy", CSP);
        http.setHeader("X-Content-Type-Options", "nosniff");
        http.setHeader("X-Frame-Options", "DENY");
        http.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
    }
}
