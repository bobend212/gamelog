package com.matkon.gamelog.infrastructure.user;

import com.matkon.gamelog.domain.user.ports.in.CreateInitialAdminUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(AdminAccountProperties.class)
class AdminAccountInitializer implements ApplicationRunner {

    private final AdminAccountProperties adminAccountProperties;
    private final CreateInitialAdminUseCase createInitialAdminUseCase;

    @Override
    public void run(ApplicationArguments args) {
        createInitialAdminUseCase.createInitialAdmin(adminAccountProperties.username(), adminAccountProperties.password());
    }
}
