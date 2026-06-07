package ar.uba.fi.ingsoft1.product_example.public_booking.service;

import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.public_booking.dto.PublicEmployeeDTO;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PublicEmployeeService {

    private final ProviderLookupService providerLookupService;
    private final EmployeeRepository employeeRepository;

    @Transactional(readOnly = true)
    public PageResponse<PublicEmployeeDTO> getEmployeesForService(String slug, Long serviceId, int page, int size) {
        User provider = providerLookupService.findBySlug(slug);

        List<PublicEmployeeDTO> allItems = employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)
                .stream()
                .filter(emp -> emp.getAssignedServices().stream().anyMatch(s -> s.getId().equals(serviceId)))
                .map(emp -> new PublicEmployeeDTO(emp.getId(), emp.getName(), emp.getRole()))
                .toList();

        long totalElements = allItems.size();
        int startIdx = page * size;
        int endIdx = Math.min(startIdx + size, allItems.size());
        
        List<PublicEmployeeDTO> pageContent = (startIdx < allItems.size()) 
            ? allItems.subList(startIdx, endIdx) 
            : List.of();

        return PageResponse.of(pageContent, page, size, totalElements);
    }
}