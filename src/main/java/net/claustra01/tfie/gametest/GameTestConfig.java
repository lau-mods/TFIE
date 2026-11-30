package net.claustra01.tfie.gametest;

public final class GameTestConfig
{
    private GameTestConfig()
    {
    }

    public static String expectedMod()
    {
        return System.getProperty("tfie.gametest.expectedMod", "minimal");
    }

    public static boolean disabledMaterials()
    {
        return expectedMod().equals("disabled-materials")
                || expectedMod().equals("disabled-materials-ig");
    }
}
