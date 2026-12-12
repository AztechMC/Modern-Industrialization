/*
 * MIT License
 *
 * Copyright (c) 2020 Azercoco & Technici4n
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package aztech.modern_industrialization.test.framework;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.test.FluidPipeTests;
import aztech.modern_industrialization.test.GeneratorTests;
import aztech.modern_industrialization.test.MultiblockTests;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

public final class MIGameTests {
    private MIGameTests() {}

    private static final List<Class<?>> TEST_CLASSES = List.of(
            FluidPipeTests.class,
            GeneratorTests.class,
            MultiblockTests.class);

    public static void init(IEventBus bus) {
        bus.addListener(MIGameTests::registerTestFunctions);
        bus.addListener(MIGameTests::registerGameTests);
    }

    private static void registerTestFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, register -> {
            for (var testClass : TEST_CLASSES) {
                for (var testMethod : testClass.getMethods()) {
                    var gametest = testMethod.getAnnotation(MIGameTest.class);
                    if (gametest == null) {
                        continue;
                    }

                    var testId = MI.id(testMethod.getName().toLowerCase(Locale.ROOT));

                    register.register(testId, gameTestHelper -> {
                        try {
                            var testObject = testClass.getConstructor().newInstance();
                            testMethod.invoke(testObject, new MIGameTestHelper(gameTestHelper.testInfo));
                        } catch (ReflectiveOperationException e) {
                            throw new RuntimeException(e);
                        }
                    });
                }
            }
        });
    }

    private static void registerGameTests(RegisterGameTestsEvent event) {
        var environments = new HashMap<String, Holder<TestEnvironmentDefinition<?>>>();
        for (var testClass : TEST_CLASSES) {
            for (var testMethod : testClass.getMethods()) {
                var gametest = testMethod.getAnnotation(MIGameTest.class);
                if (gametest == null) {
                    continue;
                }

                var environment = environments.computeIfAbsent(
                        gametest.batch().isEmpty() ? "default" : gametest.batch(),
                        name -> event.registerEnvironment(MI.id(name.toLowerCase(Locale.ROOT))));

                var testId = MI.id(testMethod.getName().toLowerCase(Locale.ROOT));

                event.registerTest(testId, new FunctionGameTestInstance(
                        ResourceKey.create(Registries.TEST_FUNCTION, testId),
                        new TestData<>(
                                environment,
                                MI.id("empty"),
                                gametest.timeoutTicks(),
                                gametest.setupTicks(),
                                gametest.required(),
                                StructureUtils.getRotationForRotationSteps(gametest.rotationSteps()),
                                gametest.manualOnly(),
                                gametest.attempts(),
                                gametest.requiredSuccesses(),
                                gametest.skyAccess(),
                                0)));
            }
        }
    }
}
