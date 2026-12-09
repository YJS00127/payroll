package payroll.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import payroll.common.dto.ResultDTO;
import payroll.common.security.CustomUserDetails;
import payroll.entity.User;
import payroll.user.dto.*;

import java.util.List;

public interface UserService {

    Page<UserResponseDTO> findUser(UserSearchDTO searchDTO, Pageable pageable);

    UserResponseDTO findUserById(Long id);

    Page<UserHistoryResponseDTO> findUserHistory(UserHistorySearchDTO searchDTO, Pageable pageable);

    Page<LoginHistoryResponseDTO> findLoginHistory(LoginHistorySearchDTO searchDTO, Pageable pageable);

    ResultDTO createUser(CustomUserDetails userDetails, UserRequestDTO requestDTO);

    ResultDTO resetUserPw(CustomUserDetails userDetails, Long id);

    ResultDTO deleteUser(CustomUserDetails userDetails, Long id);

    ResultDTO deleteSelectedUser(CustomUserDetails userDetails, List<Long> ids);

    ResultDTO unlockedSelectedUser(CustomUserDetails userDetails, List<Long> ids);

    void saveLoginHistory(String userId, String failReason);

    void loginSuccess(String userId);

    User loginFailure(String userId);

    void loginFailureHistory(String userId, String failReason, boolean badCredentials);

    UserResponseDTO findMyAccount(String userId);

    ResultDTO updateUserName(CustomUserDetails userDetails, AccountRequestDTO requestDTO);

    ResultDTO updatePassword(CustomUserDetails userDetails, PasswordRequestDTO requestDTO);
}
