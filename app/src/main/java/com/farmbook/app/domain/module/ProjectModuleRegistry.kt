package com.farmbook.app.domain.module

import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.feature.cow.CowProjectModule
import com.farmbook.app.feature.crop.CropProjectModule
import com.farmbook.app.feature.fish.FishProjectModule
import com.farmbook.app.feature.poultry.PoultryProjectModule
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectModuleRegistry @Inject constructor(modules: Set<@JvmSuppressWildcards ProjectModule>) {
    private val byType: Map<ProjectModuleType, ProjectModule> = modules.associateBy { it.type }

    fun moduleFor(type: ProjectModuleType): ProjectModule = byType[type] ?: error("Missing ProjectModule for $type")

    fun allModules(): List<ProjectModule> = ProjectModuleType.entries.mapNotNull { byType[it] }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ProjectModulesBindingModule {
    @Binds @IntoSet
    abstract fun bindCowModule(impl: CowProjectModule): ProjectModule

    @Binds @IntoSet
    abstract fun bindPoultryModule(impl: PoultryProjectModule): ProjectModule

    @Binds @IntoSet
    abstract fun bindFishModule(impl: FishProjectModule): ProjectModule

    @Binds @IntoSet
    abstract fun bindCropModule(impl: CropProjectModule): ProjectModule
}
