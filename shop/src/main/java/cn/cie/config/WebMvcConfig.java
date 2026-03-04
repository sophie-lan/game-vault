package cn.cie.config;

import cn.cie.interceptor.AdminInterceptor;
import cn.cie.interceptor.AuthInterceptor;
import cn.cie.interceptor.LoginInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private AuthInterceptor authInterceptor;
    @Autowired
    private LoginInterceptor loginInterceptor;
    @Autowired
    private AdminInterceptor adminInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 全局：根据 token 识别当前用户
        registry.addInterceptor(authInterceptor);

        // 需要登录的路径
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/user/*", "/order/*")
                .excludePathPatterns("/user/findpassword", "/user/sendfetchpwdmail");

        // 管理员路径
        registry.addInterceptor(adminInterceptor)
                .addPathPatterns("/admin/*")
                .excludePathPatterns("/admin/login");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/img/**").addResourceLocations("/WEB-INF/image/");
        registry.addResourceHandler("/css/**").addResourceLocations("/WEB-INF/css/");
        registry.addResourceHandler("/js/**").addResourceLocations("/WEB-INF/js/");
    }
}
