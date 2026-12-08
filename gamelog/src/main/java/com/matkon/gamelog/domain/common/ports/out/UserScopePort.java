package com.matkon.gamelog.domain.common.ports.out;

import java.util.function.Supplier;

public interface UserScopePort {

    <T> T acrossAllUsers(Supplier<T> action);
}
