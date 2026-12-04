package payroll.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import payroll.common.dto.ResultDTO;
import payroll.user.dto.*;

import java.util.List;

public interface UserService {

    Page<UserResponseDTO> findUser(UserSearchDTO searchDTO, Pageable pageable);

    UserResponseDTO findUserById(Long id);

    ResultDTO createUser(UserRequestDTO requestDTO);

    ResultDTO resetUserPw(Long id);

    ResultDTO deleteUser(Long id);

    ResultDTO deleteSelectedUser(List<Long> ids);

    ResultDTO unlockedSelectedUser(List<Long> ids);

    void saveLoginHistory(String userId, String failReason);

    void loginSuccess(String userId);

    void loginFailure(String userId, String failReason, boolean badCredentials);

    UserResponseDTO findMyAccount(String userId);

    ResultDTO updateUserName(String userId, AccountRequestDTO requestDTO);

    ResultDTO updatePassword(String userId, PasswordRequestDTO requestDTO);
}
