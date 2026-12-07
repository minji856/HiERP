package com.hi_erp.security.config;


import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/**
 * Spring Security 인증과 폼 로그인 설정관련 환경설정 Class 입니다.
 */
@Configuration
@EnableWebSecurity // 스프링 Security 필터가 스프링 기본 필터체인에 등록되서 Security 지원을 가능하게 함
@RequiredArgsConstructor
@EnableMethodSecurity(securedEnabled = true) // 접근 권한 Secured 메서드 기능을 가능하게 함
public class SecurityConfig {

    private final UserDetailsService userDetailsService;

    // 패스워드 인코더로 사용할 빈 등록
    // 단방향 암호화가 아닌 BCrypt암호화 알고리즘을 사용하기 때문에
    @Bean
    public BCryptPasswordEncoder bCryptPasswordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 세션 정보 관리 빈 등록
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, CustomAuthenticationSuccessHandler customAuthenticationSuccessHandler) throws Exception {
        http    .csrf(AbstractHttpConfigurer::disable) // RESTapi 이용으로 csrf(cross site request forgery)는 비활성화
                .httpBasic(AbstractHttpConfigurer::disable) // HTTP basic 비활성화
                // h2-console 접근 시 localhost 거부로 인하여 xFrame 옵션 변경 (배포시 제거)
                .headers( headersConfigurer -> headersConfigurer
                        .frameOptions( HeadersConfigurer.FrameOptionsConfig::sameOrigin
                        )
                )
                .authorizeHttpRequests(authorize -> authorize
                        // requestMatchers().permitAll() 에 지정된 Url 들은 인증,인가 없이도 접근 가능
                        // 테스트를 위해 h2-console/**(배포시 제거)
                        .requestMatchers("/admin/**","/api/admin/**").hasRole("ADMIN") // 관리자만 접근 가능
                        .requestMatchers("/signUp","/","/login","/notice/**",
                        "/join","/account/**", "/css/**", "/js/**", "/h2-console/**",
                        "/api/**", "/calendar" ,"/mail" , "/attendance/**","/leaves/**")
                        .permitAll()
                        .requestMatchers("/user/**").hasRole("USER") // ROLE_USER 를 가진 사용자만 접근 가능
                        .anyRequest().authenticated())

                /* 폼 로그인 처리 */
                .formLogin(form -> form.loginPage("/") // 커스텀 로그인 페이지 지정
                        .loginProcessingUrl("/account/login-process") // submit 받을 url
                        .usernameParameter("email") // submit할 아이디
                        .passwordParameter("password") // submit할 비밀번호
                        .successHandler(customAuthenticationSuccessHandler) // 임시 비밀번호 로그인 유저용 핸들러 장착
                        // .defaultSuccessUrl("/account/main", true) // 정상적 인증 처리 후 이동하는 페이지
                        .failureHandler((request, response, exception) -> {

                            if (exception instanceof LockedException) {
                                response.sendRedirect("/?banned");
                            } else {
                                response.sendRedirect("/?error");
                            }
                        }) // 로그인 실패 시 이동 페이지
                        .permitAll())

                /* 폼 로그아웃 처리 */
                .logout(logout -> logout
                        .logoutUrl("/account/logout")
                        .logoutSuccessUrl("/") // 로그아웃 성공 후 이동할 URL
                        .permitAll()
                        .invalidateHttpSession(true)) // 로그아웃 후 세션 무효화

                // 세션 정책
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .maximumSessions(-1)
                        .sessionRegistry(sessionRegistry())
                        .expiredUrl("/?expired")
                );

        return http.build();
    }
}
