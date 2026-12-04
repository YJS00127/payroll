package payroll.user;

import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import payroll.common.dto.ResultDTO;
import payroll.entity.LoginHistory;
import payroll.entity.User;
import payroll.repository.LoginHistoryRepository;
import payroll.repository.UserRepository;
import payroll.user.dto.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService{

    private final UserRepository userRepository;
    private final LoginHistoryRepository loginHistoryRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public Page<UserResponseDTO> findUser(UserSearchDTO searchDTO, Pageable pageable){
        Specification<User> spec = createSpec(searchDTO);

        return userRepository.findAll(spec, pageable)
                .map(UserResponseDTO::new);
    }

    @Override
    public UserResponseDTO findUserById(Long id){
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));
        return new UserResponseDTO(user);
    }

    @Override
    public ResultDTO createUser(UserRequestDTO requestDTO){
        if(userRepository.existsByUserId(requestDTO.getUserId())){
            throw new EntityExistsException("이미 존재하는 아이디입니다");
        }

        if(!requestDTO.getPassword().equals(requestDTO.getPasswordConfirm())){
            throw new IllegalArgumentException("비밀번호가 일치하지 않습니다");
        }

        User user = User.builder()
                .userName(requestDTO.getUserName())
                .userId(requestDTO.getUserId())
                .password(passwordEncoder.encode(requestDTO.getPassword()))
                .role(requestDTO.getRole())
                .build();

        userRepository.save(user);

        return new ResultDTO("success", (requestDTO.getRole() + "권한 계정 생성 완료"));
    }

    @Override
    @Transactional
    public ResultDTO resetUserPw(Long id){
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));

        user.resetPw(passwordEncoder.encode(user.getUserId()));

        return new ResultDTO("success", user.getUserId() + " 비밀번호 초기화 완료");
    }

    @Override
    @Transactional
    public ResultDTO deleteUser(Long id){
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));

        user.delete();

        return new ResultDTO("success", user.getUserId() + " 삭제 완료");
    }

    @Override
    @Transactional
    public ResultDTO deleteSelectedUser(List<Long> ids){
        List<User> users = userRepository.findAllById(ids);

        if(users.size() != Set.copyOf(ids).size()){
            log.warn("(일괄 삭제) 조회된 사용자 수와 선택된 사용자 수가 맞지 않음");
            throw new IllegalArgumentException("존재하지 않는 사용자가 포함되어 있습니다");
        }

        users.forEach(User::delete);

        return new ResultDTO("success", "사용자 " + ids.size() + "명 삭제 성공");
    }

    @Override
    @Transactional
    public ResultDTO unlockedSelectedUser(List<Long> ids){
        List<User> users = userRepository.findAllById(ids);

        if(users.size() != Set.copyOf(ids).size()){
            log.warn("(잠금 해제) 조회된 사용자 수와 선택된 사용자 수가 맞지 않음");
            throw new IllegalArgumentException("존재하지 않는 사용자가 포함되어 있습니다");
        }

        for(User user: users){
            if(user.getLockedUntil() != null){
                user.unlockedAccount();
            } else {
                throw new IllegalArgumentException("잠금 상태가 아닌 사용자가 포함되어있습니다");
            }
        }

        return new ResultDTO("success", "사용자 " + users.size() + "명 잠금 해제 완료");
    }

    @Override
    @Transactional
    public void saveLoginHistory(String userId, String failReason){
        LoginHistory loginHistory = LoginHistory.builder()
                .userId(userId)
                .loginResult(failReason == null ? "SUCCESS" : "FAILURE")
                .failReason(failReason)
                .createdAt(LocalDateTime.now())
                .build();

        loginHistoryRepository.save(loginHistory);
    }

    @Override
    @Transactional
    public void loginSuccess(String userId){
        User user = userRepository.findUserForUpdate(userId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));

        user.loginSuccess();

        saveLoginHistory(userId, null);
    }

    @Override
    @Transactional
    public void loginFailure(String userId, String failReason, boolean badCredentials){
        if(userId != null && badCredentials){
            User user = userRepository.findUserForUpdate(userId)
                    .orElse(null);

            if(user != null && !user.isLocked()){
                user.loginFailure();
            }
        }

        saveLoginHistory(userId, failReason);
    }

    @Override
    @Transactional
    public UserResponseDTO findMyAccount(String userId){
        User user = userRepository.findByUserIdAndDeleteYn(userId, "N")
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));

        return new UserResponseDTO(user);
    }

    @Override
    @Transactional
    public ResultDTO updateUserName(String userId, AccountRequestDTO requestDTO){
        User user = userRepository.findByUserIdAndDeleteYn(userId, "N")
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));

        if(user.getUserName().equals(requestDTO.getUserName())){
            throw new IllegalArgumentException("변경된 정보가 없습니다");
        }

        user.updateUserName(requestDTO.getUserName());

        return new ResultDTO("success", "사용자 이름 변경 완료");
    }

    @Override
    @Transactional
    public ResultDTO updatePassword(String userId, PasswordRequestDTO requestDTO){
        User user = userRepository.findByUserIdAndDeleteYn(userId, "N")
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));

        if(!passwordEncoder.matches(requestDTO.getCurrentPassword(), user.getPassword())){
            throw new IllegalArgumentException("현재 비밀번호가 일치하지 않습니다");
        }

        if(!requestDTO.getNewPassword().equals(requestDTO.getNewPasswordConfirm())){
            throw new IllegalArgumentException("새 비밀번호가 일치하지 않습니다");
        }

        if(passwordEncoder.matches(requestDTO.getCurrentPassword(), passwordEncoder.encode(requestDTO.getNewPassword()))){
            throw new IllegalArgumentException("기존 비밀번호와 동일한 비밀번호입니다");
        }

        user.updatePassword(passwordEncoder.encode(requestDTO.getNewPassword()));

        return new ResultDTO("success", "비밀번호 변경 완료");
    }

    private Specification<User> createSpec(UserSearchDTO searchDTO){
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            String keyword = searchDTO.getKeyword();

            predicates.add(cb.equal(root.get("deleteYn"), "N"));

            if (StringUtils.hasText(keyword)) {
                predicates.add(cb.or(
                        cb.like(root.get("userName"), keyword),
                        cb.like(root.get("userId"), keyword)
                ));
            }

            if (searchDTO.getRole() != null) {
                predicates.add(cb.equal(root.get("role"), searchDTO.getRole()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
