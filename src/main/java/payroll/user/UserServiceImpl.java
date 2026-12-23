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
import payroll.common.security.CustomUserDetails;
import payroll.entity.LoginHistory;
import payroll.entity.User;
import payroll.entity.UserHistory;
import payroll.repository.LoginHistoryRepository;
import payroll.repository.UserHistoryRepository;
import payroll.repository.UserRepository;
import payroll.user.dto.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService{

    private final UserRepository userRepository;
    private final UserHistoryRepository userHistoryRepository;
    private final LoginHistoryRepository loginHistoryRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public Page<UserResponseDTO> findUser(UserSearchDTO searchDTO, Pageable pageable){
        Specification<User> spec = createUserSpec(searchDTO);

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
    public Page<UserHistoryResponseDTO> findUserHistory(UserHistorySearchDTO searchDTO, Pageable pageable){
        Specification<UserHistory> spec = createUserHistorySpec(searchDTO);

        return userHistoryRepository.findAll(spec, pageable)
                .map(UserHistoryResponseDTO::new);
    }

    @Override
    public Page<LoginHistoryResponseDTO> findLoginHistory(LoginHistorySearchDTO searchDTO, Pageable pageable){
        Specification<LoginHistory> spec = createLoginHistorySpec(searchDTO);

        return loginHistoryRepository.findAll(spec, pageable)
                .map(LoginHistoryResponseDTO::new);
    }


    @Override
    public ResultDTO createUser(CustomUserDetails userDetails, UserRequestDTO requestDTO){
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

        userHistoryRepository.save(
                UserHistory.builder()
                        .userId(requestDTO.getUserId())
                        .modifiedBy(userDetails.getUsername())
                        .changeType("사용자 계정 생성")
                        .build()
        );


        return new ResultDTO("success", (requestDTO.getRole() + "권한 계정 생성 완료"));
    }

    @Override
    @Transactional
    public ResultDTO resetUserPw(CustomUserDetails userDetails, Long id){
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));

        user.resetPw(passwordEncoder.encode(user.getUserId()));

        userHistoryRepository.save(
                UserHistory.builder()
                        .userId(user.getUserId())
                        .modifiedBy(userDetails.getUsername())
                        .changeType("비밀번호 초기화")
                        .build()
        );

        return new ResultDTO("success", user.getUserId() + " 비밀번호 초기화 완료");
    }

    @Override
    @Transactional
    public ResultDTO deleteUser(CustomUserDetails userDetails, Long id){
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));

        user.delete();

        userHistoryRepository.save(
                UserHistory.builder()
                        .userId(user.getUserId())
                        .modifiedBy(userDetails.getUsername())
                        .changeType("사용자 계정 삭제")
                        .build()
        );

        return new ResultDTO("success", user.getUserId() + " 계정 삭제 완료");
    }

    @Override
    @Transactional
    public ResultDTO deleteSelectedUser(CustomUserDetails userDetails, List<Long> ids){
        List<User> users = userRepository.findAllById(ids);

        if(users.size() != Set.copyOf(ids).size()){
            log.warn("(일괄 삭제) 조회된 사용자 수와 선택된 사용자 수가 맞지 않음");
            throw new IllegalArgumentException("존재하지 않는 사용자가 포함되어 있습니다");
        }

        for(User user : users){
            user.delete();

            userHistoryRepository.save(
                    UserHistory.builder()
                            .userId(user.getUserId())
                            .modifiedBy(userDetails.getUsername())
                            .changeType("사용자 계정 삭제")
                            .build()
            );
        }

        return new ResultDTO("success", "사용자 계정 " + ids.size() + "개 삭제 성공");
    }

    @Override
    @Transactional
    public ResultDTO unlockedSelectedUser(CustomUserDetails userDetails, List<Long> ids){
        List<User> users = userRepository.findAllById(ids);

        if(users.size() != Set.copyOf(ids).size()){
            log.warn("(잠금 해제) 조회된 사용자 수와 선택된 사용자 수가 맞지 않음");
            throw new IllegalArgumentException("존재하지 않는 사용자가 포함되어 있습니다");
        }

        for(User user: users){
            if(user.getLockedUntil() != null || user.getLoginFailCount()>=15){
                user.unlockedAccount();

                userHistoryRepository.save(
                        UserHistory.builder()
                                .userId(user.getUserId())
                                .modifiedBy(userDetails.getUsername())
                                .changeType("사용자 계정 잠금 해제")
                                .build()
                        );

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
    public User loginFailure(String userId){
        User user = userRepository.findUserForUpdate(userId)
                .orElse(null);

            if(user != null && !user.isLocked()){
                user.loginFailure();
            }

            return user;
    }


    @Override
    @Transactional
    public void loginFailureHistory(String userId, String failReason, boolean badCredentials) {
        if(userId != null && badCredentials){
            saveLoginHistory(userId, failReason);
        }
    }

    @Override
    @Transactional
    public UserResponseDTO findMyAccount(String userId){
        User user = userRepository.findByUserIdAndDeleteYn(userId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));

        return new UserResponseDTO(user);
    }

    @Override
    @Transactional
    public ResultDTO updateUserName(CustomUserDetails userDetails, AccountRequestDTO requestDTO){
        User user = userRepository.findByUserIdAndDeleteYn(userDetails.getUsername())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다"));

        if(user.getUserName().equals(requestDTO.getUserName())){
            throw new IllegalArgumentException("변경된 정보가 없습니다");
        }

        // 변경 전 사용자명
        String previousUserName = user.getUserName();

        user.updateUserName(requestDTO.getUserName());

        userHistoryRepository.save(
                UserHistory.builder()
                        .userId(userDetails.getUsername())
                        .modifiedBy(userDetails.getUsername())
                        .changeType("사용자명 변경")
                        .previousValue(previousUserName)
                        .newValue(requestDTO.getUserName())
                        .build()
        );

        return new ResultDTO("success", "사용자명 변경 완료");
    }

    @Override
    @Transactional
    public ResultDTO updatePassword(CustomUserDetails userDetails, PasswordRequestDTO requestDTO){
        User user = userRepository.findByUserIdAndDeleteYn(userDetails.getUsername())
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

        userHistoryRepository.save(
                UserHistory.builder()
                        .userId(user.getUserId())
                        .modifiedBy(user.getUserId())
                        .changeType("비밀번호 변경")
                        .build()
        );

        return new ResultDTO("success", "비밀번호 변경 완료");
    }

    private Specification<User> createUserSpec(UserSearchDTO searchDTO){
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("deleteYn"), "N"));

            if (StringUtils.hasText(searchDTO.getKeyword())) {
                String keyword = "%" + searchDTO.getKeyword().trim() + "%";

                List<Long> ids = userRepository.findIdsByUserIdOrUserName(keyword);

                predicates.add(root.get("id").in(ids));
            }

            if (searchDTO.getRole() != null) {
                if(searchDTO.getRole() == UserRole.ADMIN){
                    predicates.add(root.get("role").in(UserRole.SUPER_ADMIN, UserRole.ADMIN));
                } else {
                    predicates.add(cb.equal(root.get("role"), searchDTO.getRole()));
                }
            }

            query.orderBy(cb.asc(
                    cb.selectCase(root.get("role"))
                            .when("SUPER_ADMIN", 1)
                            .when("ADMIN", 2)
                            .when("ATTENDANCE_MANAGER", 3)
                            .when("PAYROLL_MANAGER", 4)
                            .when("USER", 5)
                            .otherwise(6)
            ));

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Specification<UserHistory> createUserHistorySpec(UserHistorySearchDTO searchDTO){
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(searchDTO.getUserId())) {
                String userId = "%" + searchDTO.getUserId().trim() + "%";

                predicates.add(cb.like(root.get("userId"), userId));
            }

            if(StringUtils.hasText(searchDTO.getModifiedBy())){
                String modifiedBy = "%" + searchDTO.getModifiedBy().trim() + "%";

                predicates.add(cb.like(root.get("modifiedBy"), modifiedBy));
            }

            if(StringUtils.hasText(searchDTO.getChangeType())){
                predicates.add(cb.equal(root.get("changeType"), searchDTO.getChangeType()));
            }

            query.orderBy(cb.desc(root.get("modifiedAt")));

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Specification<LoginHistory> createLoginHistorySpec(LoginHistorySearchDTO searchDTO){
        return(root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if(StringUtils.hasText(searchDTO.getUserId())){
                String userId = "%" + searchDTO.getUserId().trim() + "%";

                List<Long> ids = loginHistoryRepository.findIdsByUserId(userId);

                predicates.add(root.get("id").in(ids));
            }

            if(StringUtils.hasText(searchDTO.getLoginResult())){
                predicates.add(cb.equal(root.get("loginResult"), searchDTO.getLoginResult()));
            }

            if(searchDTO.getCreatedAt() != null){
                LocalDate date = searchDTO.getCreatedAt();

                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("createdAt"), date.atStartOfDay()));

                predicates.add(cb.lessThan(
                        root.get("createdAt"), date.plusDays(1).atStartOfDay()));
            }

            query.orderBy(cb.desc(root.get("createdAt")));

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
