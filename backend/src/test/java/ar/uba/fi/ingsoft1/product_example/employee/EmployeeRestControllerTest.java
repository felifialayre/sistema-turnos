package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = EmployeeRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class EmployeeRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeService employeeService;

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void getAllEmployeesReturnsListWhenAuthenticated() throws Exception {
        var employee = new EmployeeDTO(1L, "Maria Lopez", null, "Recepcionista", null, "maria@mail.com", true, false);
        PageResponse<EmployeeDTO> response = PageResponse.of(List.of(employee), 0, 10, 1L);
        when(employeeService.getEmployees(new EmployeeSearchDTO(Optional.empty(), 0, 10, Optional.empty()))).thenReturn(response);

        mockMvc.perform(get("/employees").contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].name").value("Maria Lopez"),
                        jsonPath("$.content[0].role").value("Recepcionista"),
                        jsonPath("$.content[0].email").value("maria@mail.com"),
                        jsonPath("$.content[0].active").value(true)
                );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void getEmployeesFilteredByActiveFalse() throws Exception {
        var employee = new EmployeeDTO(1L, "Maria Lopez", null, "Recepcionista", null, "maria@mail.com", false, false);
        PageResponse<EmployeeDTO> response = PageResponse.of(List.of(employee), 0, 10, 1L);
        when(employeeService.getEmployees(new EmployeeSearchDTO(Optional.of(false), 0, 10, Optional.empty()))).thenReturn(response);

        mockMvc.perform(get("/employees").param("active", "false").contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].active").value(false)
                );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void getEmployeeByIdReturnsEmployee() throws Exception {
        var employee = new EmployeeDTO(1L, "Maria Lopez", null, "Recepcionista", null, "maria@mail.com", true, false);
        when(employeeService.getEmployeeById(1L)).thenReturn(Optional.of(employee));

        mockMvc.perform(get("/employees/1").contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(1L),
                        jsonPath("$.name").value("Maria Lopez")
                );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void getAbsentEmployeeByIdReturns404() throws Exception {
        when(employeeService.getEmployeeById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/employees/99").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createEmployeeSuccessfully() throws Exception {
        var create = new EmployeeCreateDTO("Maria Lopez", null, "Recepcionista", null, "maria@mail.com");
        var result = new EmployeeDTO(1L, "Maria Lopez", null, "Recepcionista", null, "maria@mail.com", true, false);
        when(employeeService.createEmployee(create)).thenReturn(result);

        mockMvc.perform(post("/employees")
                        .content("{\"name\":\"Maria Lopez\",\"role\":\"Recepcionista\",\"email\":\"maria@mail.com\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").value(1L),
                        jsonPath("$.name").value("Maria Lopez"),
                        jsonPath("$.active").value(true)
                );
    }

    @Test
    @WithMockUser
    void createEmployeeWithRegularUserIsForbidden() throws Exception {
        mockMvc.perform(post("/employees")
                        .content("{\"name\":\"Maria Lopez\",\"role\":\"Recepcionista\",\"email\":\"maria@mail.com\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    void getEmployeesWithRegularUserIsForbidden() throws Exception {
        mockMvc.perform(get("/employees").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectsCreateWithBlankName() throws Exception {
        mockMvc.perform(post("/employees")
                        .content("{\"name\":\"\",\"role\":\"Recepcionista\",\"contact\":\"maria@mail.com\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectsCreateWithInvalidContact() throws Exception {
        mockMvc.perform(post("/employees")
                        .content("{\"name\":\"Maria Lopez\",\"role\":\"Recepcionista\",\"email\":\"contacto-invalido\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectsUpdateWithBlankName() throws Exception {
        mockMvc.perform(patch("/employees/1")
                        .content("{\"name\":\"\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectsUpdateWithInvalidContact() throws Exception {
        mockMvc.perform(patch("/employees/1")
                        .content("{\"email\":\"contacto-invalido\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createAcceptsPhoneContact() throws Exception {
        var create = new EmployeeCreateDTO("Maria Lopez", null, "Recepcionista", "+54 11 2233-4455", null);
        var result = new EmployeeDTO(1L, "Maria Lopez", null, "Recepcionista", "+54 11 2233-4455", null, true, false);
        when(employeeService.createEmployee(create)).thenReturn(result);

        mockMvc.perform(post("/employees")
                        .content("{\"name\":\"Maria Lopez\",\"role\":\"Recepcionista\",\"phone\":\"+54 11 2233-4455\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void deactivateEmployeeSuccessfully() throws Exception {
        var update = new EmployeeUpdateDTO(null, null, null, null, null, false);
        var result = new EmployeeDTO(1L, "Maria Lopez", null, "Recepcionista", null, "maria@mail.com", false, false);
        when(employeeService.updateEmployee(1L, update)).thenReturn(Optional.of(result));

        mockMvc.perform(patch("/employees/1")
                        .content("{\"active\":false}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.active").value(false)
                );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void deactivateEmployeeFromActionEndpoint() throws Exception {
        var result = new EmployeeDTO(1L, "Maria Lopez", null, "Recepcionista", null, "maria@mail.com", false, false);
        when(employeeService.deactivateEmployee(1L)).thenReturn(Optional.of(result));

        mockMvc.perform(patch("/employees/1/deactivate").contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.active").value(false)
                );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void reactivateEmployeeSuccessfully() throws Exception {
        var update = new EmployeeUpdateDTO(null, null, null, null, null, true);
        var result = new EmployeeDTO(1L, "Maria Lopez", null, "Recepcionista", null, "maria@mail.com", true, false);
        when(employeeService.updateEmployee(1L, update)).thenReturn(Optional.of(result));

        mockMvc.perform(patch("/employees/1")
                        .content("{\"active\":true}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.active").value(true)
                );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void activateEmployeeFromActionEndpoint() throws Exception {
        var result = new EmployeeDTO(1L, "Maria Lopez", null, "Recepcionista", null, "maria@mail.com", true, false);
        when(employeeService.activateEmployee(1L)).thenReturn(Optional.of(result));

        mockMvc.perform(patch("/employees/1/activate").contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.active").value(true)
                );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void updateAbsentEmployeeReturns404() throws Exception {
        when(employeeService.updateEmployee(99L, new EmployeeUpdateDTO(null, null, null, null, null, false)))
                .thenReturn(Optional.empty());

        mockMvc.perform(patch("/employees/99")
                        .content("{\"active\":false}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void deleteEmployeeWithRegularUserIsForbidden() throws Exception {
        mockMvc.perform(delete("/employees/1").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void deleteEmployeeSuccessfully() throws Exception {
        doNothing().when(employeeService).deleteEmployee(1L);

        mockMvc.perform(delete("/employees/1").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());
    }
}
