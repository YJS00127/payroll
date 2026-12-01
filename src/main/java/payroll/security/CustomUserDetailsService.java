//package payroll.security;
//
//import lombok.RequiredArgsConstructor;
//import org.springframework.security.core.userdetails.UserDetails;
//import org.springframework.security.core.userdetails.UserDetailsService;
//import org.springframework.security.core.userdetails.UsernameNotFoundException;
//import org.springframework.stereotype.Service;
//import payroll.entity.User;
//import payroll.repository.UserRepository;
//
//@Service
//@RequiredArgsConstructor
//public class CustomUserDetailsService implements UserDetailsService {
//
//    private final UserRepository userRepository;
//
//    @Override
//    public UserDetails loadUserByUsername(String username) {
//            User user = userRepository.findByUserIdAndDeleteYn(username, "N")
//                    .orElseThrow(() -> new UsernameNotFoundException("존재하지 않는 사용자입니다"));
//
//            return new CustomUserDetails(user);
//    }
//}
