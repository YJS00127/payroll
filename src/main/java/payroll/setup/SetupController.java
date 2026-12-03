package payroll.setup;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import payroll.common.dto.ResultDTO;
import payroll.setup.dto.SetupRequestDTO;

@RestController
@RequestMapping("/api/setup")
@RequiredArgsConstructor
public class SetupController {
    private final SetupService setupService;

    @PostMapping
    public ResponseEntity<ResultDTO> saveUser(@Valid @RequestBody SetupRequestDTO requestDTO){
        return ResponseEntity.ok(setupService.saveFirstUser(requestDTO));
    }
}
