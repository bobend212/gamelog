package com.matkon.gamelog.domain.game.ports.in;

import com.matkon.gamelog.domain.game.model.dashboard.DashboardDto;

public interface GetGameDashboardUseCase {

    DashboardDto getDashboard();
}
