package com.kyc.services;

import com.kyc.config.KycProperties;
import com.kyc.repositories.StaffUserRepository;
import java.time.Instant;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class StaffBootstrapRunner implements ApplicationRunner {

    private final StaffUserRepository users;
    private final KycProperties properties;

    public StaffBootstrapRunner(StaffUserRepository users, KycProperties properties) {
        this.users = users;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        StaffBootstrap.ensure(
                users,
                properties.admin().bootstrapEmail(),
                properties.admin().bootstrapPasswordHash(),
                Instant.now());
    }
}
