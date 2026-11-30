package net.claustra01.tfie.compat.ig;

import java.util.List;

/**
 * The unit ratios shared with F-031's Foundry integration. Each amount is an integer mB unit;
 * the IG machine multiplies this unit batch without forcing a full 100 mB per ingredient.
 */
public final class IGAlloyTable
{
    public record Unit(String outputFluid, List<Input> inputs)
    {
    }

    public record Input(String fluid, int amount)
    {
    }

    public static final List<Unit> UNITS = List.of(
            new Unit("tfc:metal/bronze", List.of(
                    new Input("tfc:metal/copper", 9),
                    new Input("tfc:metal/tin", 1))),
            new Unit("tfcm:metal/hastelloy", List.of(
                    new Input("tfc:metal/nickel", 7),
                    new Input("firmalife:metal/chromium", 3),
                    new Input("tfcm:metal/molybdenum", 2),
                    new Input("tfc:metal/wrought_iron", 1),
                    new Input("tfcm:metal/tungsten", 1))),
            new Unit("firmalife:metal/stainless_steel", List.of(
                    new Input("tfc:metal/steel", 5),
                    new Input("firmalife:metal/chromium", 2),
                    new Input("tfc:metal/nickel", 1))));

    private IGAlloyTable()
    {
    }
}
