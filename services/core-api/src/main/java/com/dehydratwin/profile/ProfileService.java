package com.dehydratwin.profile;

import com.dehydratwin.common.BusinessException;
import com.dehydratwin.haccp.AuditEventService;
import com.dehydratwin.profile.dto.FoodProfileRequest;
import com.dehydratwin.profile.dto.FoodProfileResponse;
import com.dehydratwin.profile.dto.MachineProfileRequest;
import com.dehydratwin.profile.dto.MachineProfileResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProfileService {

    private final MachineProfileRepository machineProfileRepository;
    private final FoodProfileRepository foodProfileRepository;
    private final AuditEventService auditEventService;

    public ProfileService(
            MachineProfileRepository machineProfileRepository,
            FoodProfileRepository foodProfileRepository,
            AuditEventService auditEventService
    ) {
        this.machineProfileRepository = machineProfileRepository;
        this.foodProfileRepository = foodProfileRepository;
        this.auditEventService = auditEventService;
    }

    @Transactional(readOnly = true)
    public List<MachineProfileResponse> listMachines() {
        return machineProfileRepository.findAllByOrderByIdAsc().stream()
                .map(MachineProfileResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MachineProfileResponse getMachine(Long id) {
        return MachineProfileResponse.from(findMachineOrThrow(id));
    }

    @Transactional
    public MachineProfileResponse createMachine(MachineProfileRequest request, Authentication authentication) {
        String trimmedName = request.name().trim();
        if (machineProfileRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "MACHINE_NAME_EXISTS",
                    "A machine profile with this name already exists"
            );
        }

        MachineProfile created = machineProfileRepository.save(new MachineProfile(
                trimmedName,
                request.dryerType().trim(),
                request.trayCount(),
                request.maxTempC(),
                request.ratedPowerKw(),
                request.electricityRateLkrPerKwh()
        ));

        auditEventService.record(
                authentication,
                "MACHINE_PROFILE_CREATED",
                null,
                "Created machine profile '" + created.getName() + "' (id=" + created.getId()
                        + ", maxTempC=" + created.getMaxTempC() + ", kW=" + created.getRatedPowerKw() + ")"
        );
        return MachineProfileResponse.from(created);
    }

    @Transactional
    public MachineProfileResponse updateMachine(Long id, MachineProfileRequest request, Authentication authentication) {
        MachineProfile machine = findMachineOrThrow(id);
        String trimmedName = request.name().trim();

        if (machineProfileRepository.existsByNameIgnoreCaseAndIdNot(trimmedName, id)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "MACHINE_NAME_EXISTS",
                    "Another machine profile with this name already exists"
            );
        }

        machine.setName(trimmedName);
        machine.setDryerType(request.dryerType().trim());
        machine.setTrayCount(request.trayCount());
        machine.setMaxTempC(request.maxTempC());
        machine.setRatedPowerKw(request.ratedPowerKw());
        machine.setElectricityRateLkrPerKwh(request.electricityRateLkrPerKwh());

        MachineProfile saved = machineProfileRepository.save(machine);
        auditEventService.record(
                authentication,
                "MACHINE_PROFILE_UPDATED",
                null,
                "Updated machine profile '" + saved.getName() + "' (id=" + saved.getId()
                        + ", maxTempC=" + saved.getMaxTempC() + ", kW=" + saved.getRatedPowerKw() + ")"
        );
        return MachineProfileResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<FoodProfileResponse> listFoods() {
        return foodProfileRepository.findAllByOrderByIdAsc().stream()
                .map(FoodProfileResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public FoodProfileResponse getFood(Long id) {
        return FoodProfileResponse.from(findFoodOrThrow(id));
    }

    @Transactional
    public FoodProfileResponse createFood(FoodProfileRequest request, Authentication authentication) {
        String trimmedName = request.name().trim();
        if (foodProfileRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "FOOD_NAME_EXISTS",
                    "A food profile with this name already exists"
            );
        }

        FoodProfile created = foodProfileRepository.save(new FoodProfile(
                trimmedName,
                request.category().trim(),
                request.targetAwMax(),
                request.maxSafeTempC()
        ));

        auditEventService.record(
                authentication,
                "FOOD_PROFILE_CREATED",
                null,
                "Created food profile '" + created.getName() + "' (id=" + created.getId()
                        + ", targetAwMax=" + created.getTargetAwMax()
                        + ", maxSafeTempC=" + created.getMaxSafeTempC() + ")"
        );
        return FoodProfileResponse.from(created);
    }

    @Transactional
    public FoodProfileResponse updateFood(Long id, FoodProfileRequest request, Authentication authentication) {
        FoodProfile food = findFoodOrThrow(id);
        String trimmedName = request.name().trim();

        if (foodProfileRepository.existsByNameIgnoreCaseAndIdNot(trimmedName, id)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "FOOD_NAME_EXISTS",
                    "Another food profile with this name already exists"
            );
        }

        food.setName(trimmedName);
        food.setCategory(request.category().trim());
        food.setTargetAwMax(request.targetAwMax());
        food.setMaxSafeTempC(request.maxSafeTempC());

        FoodProfile saved = foodProfileRepository.save(food);
        auditEventService.record(
                authentication,
                "FOOD_PROFILE_UPDATED",
                null,
                "Updated food profile '" + saved.getName() + "' (id=" + saved.getId()
                        + ", targetAwMax=" + saved.getTargetAwMax()
                        + ", maxSafeTempC=" + saved.getMaxSafeTempC() + ")"
        );
        return FoodProfileResponse.from(saved);
    }

    private MachineProfile findMachineOrThrow(Long id) {
        return machineProfileRepository.findById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "MACHINE_NOT_FOUND",
                        "Machine profile not found for id=" + id
                ));
    }

    private FoodProfile findFoodOrThrow(Long id) {
        return foodProfileRepository.findById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "FOOD_NOT_FOUND",
                        "Food profile not found for id=" + id
                ));
    }
}
