package payroll.common.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import payroll.entity.User;
import payroll.repository.UserRepository;

@Slf4j
@Component
@RequiredArgsConstructor
public class CustomAuthenticationProvider implements AuthenticationProvider {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    String dummyPassword;

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String username = authentication.getName();
        String password = (String) authentication.getCredentials();

        log.debug("'{}' 로그인 시도", username);

        User user = userRepository.findByUserIdAndDeleteYn(username, "N")
                .orElse(null);

        if(user == null){
            passwordEncoder.matches(password, getDummyPassword());
            log.warn("'{}' 존재하지 않는 아이디", username);
            throw new UsernameNotFoundException("아이디 또는 비밀번호가 일치하지 않습니다");
        }

        CustomUserDetails userDetails = new CustomUserDetails(user);

        if(!userDetails.isAccountNonLocked()){
            log.warn("'{}' 잠금 상태 계정 로그인 시도", username);
            throw new LockedException("잠금 상태의 계정입니다");
        }

        if(!passwordEncoder.matches(password, userDetails.getPassword())){
            log.warn("'{}' 비밀번호 불일치", username);
            throw new BadCredentialsException("아이디 또는 비밀번호가 일치하지 않습니다");
        }

        return new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }

    private synchronized String getDummyPassword(){
        if(dummyPassword == null){
            dummyPassword = passwordEncoder.encode("dummyPassword");
        }
        return dummyPassword;
    }
}
