package payroll.user;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import payroll.common.dto.ResultDTO;
import payroll.user.dto.UserRequestDTO;
import payroll.user.dto.UserResponseDTO;
import payroll.user.dto.UserSearchDTO;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/user")
public class UserController {
    private final UserService userService;

    @GetMapping
    public ResponseEntity<Page<UserResponseDTO>> getUser(@ModelAttribute UserSearchDTO searchDTO,
                                                        @PageableDefault(size=10) Pageable pageable){
        return ResponseEntity.ok(userService.findUser(searchDTO, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable Long id){
        return ResponseEntity.ok(userService.findUserById(id));
    }

    @PostMapping
    public ResponseEntity<ResultDTO> insertUser(@RequestBody UserRequestDTO requestDTO){
        return ResponseEntity.ok(userService.createUser(requestDTO));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ResultDTO> updateUser(@RequestBody UserRequestDTO requestDTO,
                                                @PathVariable Long id){
        return ResponseEntity.ok(userService.updateUser(requestDTO, id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ResultDTO> deleteUser(@PathVariable Long id){
        return ResponseEntity.ok(userService.deleteUser(id));
    }

    @DeleteMapping
    public ResponseEntity<ResultDTO> deleteSelectedUser(@RequestBody List<Long> ids){
        return ResponseEntity.ok(userService.deleteSelectedUser(ids));
    }
}
