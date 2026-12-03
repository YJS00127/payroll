package payroll.setup;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import payroll.common.dto.ResultDTO;
import payroll.entity.User;
import payroll.repository.UserRepository;
import payroll.setup.dto.SetupRequestDTO;
import payroll.user.UserRole;

@Service
@RequiredArgsConstructor
public class SetupServiceImpl implements SetupService{
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public synchronized ResultDTO saveFirstUser(SetupRequestDTO requestDTO){
        if(userRepository.count()>0){
            throw new IllegalArgumentException("최초 관리자 계정이 이미 등록되어 있습니다");
        }

        if(!requestDTO.getPassword().equals(requestDTO.getPasswordConfirm())){
            throw new IllegalArgumentException("비밀번호가 일치하지 않습니다");
        }

        User user = User.builder()
                .userName(requestDTO.getUserName())
                .userId(requestDTO.getUserId())
                .password(passwordEncoder.encode(requestDTO.getPassword()))
                .role(UserRole.SUPER_ADMIN)
                .build();

        userRepository.saveAndFlush(user);

        return new ResultDTO("success", "SUPER_ADMIN 계정 등록 성공");
    }
}
