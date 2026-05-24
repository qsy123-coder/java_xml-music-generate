package com.example.wenxin;

public final class GenerateLifecycleLogic {

    private GenerateLifecycleLogic() {
    }

    public static boolean shouldShutdownExecutorOnDestroy(boolean changingConfigurations) {
        return !changingConfigurations;
    }
}
