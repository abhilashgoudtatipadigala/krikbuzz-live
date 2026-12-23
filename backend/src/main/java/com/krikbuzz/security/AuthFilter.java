package com.krikbuzz.security;
import jakarta.servlet.*;import jakarta.servlet.http.*;import org.springframework.stereotype.Component;import org.springframework.web.filter.OncePerRequestFilter;import java.io.IOException;
@Component public class AuthFilter extends OncePerRequestFilter {
 private final TokenService tokens; public AuthFilter(TokenService t){tokens=t;}
 protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
 String h=req.getHeader("Authorization"); if(h!=null&&h.startsWith("Bearer ")){try{String token=h.substring(7);req.setAttribute("userId",tokens.userId(token));req.setAttribute("role",tokens.role(token));}catch(Exception ignored){res.setStatus(401);res.setContentType("application/json");res.getWriter().write("{\"error\":\"Invalid token\"}");return;}} chain.doFilter(req,res);
 }
}
