package payroll.setup;

import payroll.common.dto.ResultDTO;
import payroll.setup.dto.SetupRequestDTO;

public interface SetupService {
    ResultDTO saveFirstUser(SetupRequestDTO requestDTO);
}
