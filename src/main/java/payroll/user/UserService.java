package payroll.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import payroll.common.dto.ResultDTO;
import payroll.user.dto.UserRequestDTO;
import payroll.user.dto.UserResponseDTO;
import payroll.user.dto.UserSearchDTO;

import java.util.List;

public interface UserService {

    Page<UserResponseDTO> findUser(UserSearchDTO searchDTO, Pageable pageable);

    UserResponseDTO findUserById(Long id);

    ResultDTO createUser(UserRequestDTO requestDTO);

    ResultDTO updateUser(UserRequestDTO requestDTO, Long id);

    ResultDTO deleteUser(Long id);

    ResultDTO deleteSelectedUser(List<Long> ids);

    ResultDTO unlockedAccount(Long id);

    void saveLoginHistory(String userId, String failReason);

    void loginSuccess(String userId);

    void loginFailure(String userId, String failReason, boolean badCredentials);
}
