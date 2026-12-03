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
import payroll.user.dto.UserRequestDTO;
import payroll.user.dto.UserResponseDTO;
import payroll.user.dto.UserSearchDTO;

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
        if(userRepository.existsByUserId()){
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
    public ResultDTO updateUser(UserRequestDTO requestDTO, Long id){
        if(!requestDTO.getPassword().equals(requestDTO.getPasswordConfirm())){
            log.warn("비밀번호 불일치");
            throw new IllegalArgumentException("비밀번호가 일치하지 않습니다");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));

        user.update(requestDTO.getUserName(), requestDTO.getUserId(),
                passwordEncoder.encode(requestDTO.getPassword()), requestDTO.getRole());

        return new ResultDTO("success", requestDTO.getUserId() + " 수정 완료");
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
            log.warn("조회된 사용자 수와 선택된 사용자 수가 맞지 않음");
            throw new IllegalArgumentException("존재하지 않는 사용자가 포함되어 있습니다");
        }

        users.forEach(User::delete);

        return new ResultDTO("success", "사용자 " + ids.size() + "명 삭제 성공");
    }

    @Override
    public ResultDTO unlockedAccount(Long id){
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));

        user.unlockedAccount();

        return new ResultDTO("success", user.getUserId() + " 잠금 해제 완료");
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
