package fr.cpe.sdmis.backend;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.springframework.transaction.annotation.Transactional;

@AnalyzeClasses(packages = "fr.cpe.sdmis.backend", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule LAYERS_ONLY_CALL_DOWNWARDS = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .withOptionalLayers(true)
            .layer("controller")
            .definedBy("..controller..")
            .layer("listener")
            .definedBy("..listener..")
            .layer("gateway")
            .definedBy("..radio.gateway..")
            .layer("usecase")
            .definedBy("..usecase..")
            .layer("service")
            .definedBy("..service..")
            .layer("repository")
            .definedBy("..repository..")
            .layer("persistence")
            .definedBy("..persistence..")
            .layer("model")
            .definedBy("..model..")
            .whereLayer("controller")
            .mayNotBeAccessedByAnyLayer()
            .whereLayer("listener")
            .mayNotBeAccessedByAnyLayer()
            .whereLayer("gateway")
            .mayNotBeAccessedByAnyLayer()
            .whereLayer("persistence")
            .mayNotBeAccessedByAnyLayer()
            .whereLayer("usecase")
            .mayOnlyBeAccessedByLayers("controller", "listener", "gateway")
            .whereLayer("service")
            .mayOnlyBeAccessedByLayers("usecase")
            .whereLayer("repository")
            .mayOnlyBeAccessedByLayers("usecase", "service", "persistence");

    @ArchTest
    static final ArchRule USE_CASES_DO_NOT_CALL_EACH_OTHER =
            classes().that().haveSimpleNameEndingWith("UseCase").should(notDependOnAnotherClassEndingWith("UseCase"));

    @ArchTest
    static final ArchRule SERVICES_DO_NOT_CALL_EACH_OTHER = classes()
            .that()
            .haveSimpleNameEndingWith("Service")
            .should(notDependOnAnotherClassEndingWith("Service"))
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule MODEL_IS_FREE_OF_FRAMEWORKS = noClasses()
            .that()
            .resideInAPackage("..model..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework..", "jakarta.persistence..", "org.hibernate..");

    @ArchTest
    static final ArchRule CONTROLLERS_DO_NOT_RETURN_MODELS = noMethods()
            .that()
            .areDeclaredInClassesThat()
            .resideInAPackage("..controller..")
            .and()
            .areNotPrivate()
            .should()
            .haveRawReturnType(DescribedPredicate.describe(
                    "a model", returnType -> returnType.getPackageName().endsWith(".model")));

    @ArchTest
    static final ArchRule TRANSACTIONS_START_IN_USE_CASES = methods()
            .that()
            .areAnnotatedWith(Transactional.class)
            .should()
            .beDeclaredInClassesThat()
            .resideInAPackage("..usecase..");

    private static ArchCondition<JavaClass> notDependOnAnotherClassEndingWith(String suffix) {
        return new ArchCondition<>("not depend on another class ending with " + suffix) {
            @Override
            public void check(JavaClass checkedClass, ConditionEvents events) {
                checkedClass.getDirectDependenciesFromSelf().stream()
                        .filter(dependency -> !dependency.getTargetClass().equals(checkedClass))
                        .filter(dependency ->
                                dependency.getTargetClass().getSimpleName().endsWith(suffix))
                        .forEach(dependency ->
                                events.add(SimpleConditionEvent.violated(checkedClass, dependency.getDescription())));
            }
        };
    }
}
