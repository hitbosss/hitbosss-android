package com.hitbosss.core.di

import com.hitbosss.data.repository.AuthRepositoryImpl
import com.hitbosss.data.repository.ConfigRepositoryImpl
import com.hitbosss.data.repository.HitRepositoryImpl
import com.hitbosss.data.repository.LoginRepositoryImpl
import com.hitbosss.data.repository.MetricsRepositoryImpl
import com.hitbosss.data.repository.ProfilePhotoRepositoryImpl
import com.hitbosss.data.repository.ProfileRepositoryImpl
import com.hitbosss.data.repository.ProgressPhotoRepositoryImpl
import com.hitbosss.data.repository.RankingPageRepositoryImpl
import com.hitbosss.data.repository.RankingRepositoryImpl
import com.hitbosss.data.repository.TermsRepositoryImpl
import com.hitbosss.data.repository.ThemeRepositoryImpl
import com.hitbosss.data.repository.TutorialRepositoryImpl
import com.hitbosss.data.repository.UserRepositoryImpl
import com.hitbosss.data.repository.UsernameRepositoryImpl
import com.hitbosss.data.repository.WhatsNewRepositoryImpl
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ConfigRepository
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.LoginRepository
import com.hitbosss.domain.repository.MetricsRepository
import com.hitbosss.domain.repository.ProfilePhotoRepository
import com.hitbosss.domain.repository.ProfileRepository
import com.hitbosss.domain.repository.ProgressPhotoRepository
import com.hitbosss.domain.repository.RankingPageRepository
import com.hitbosss.domain.repository.RankingRepository
import com.hitbosss.domain.repository.TermsRepository
import com.hitbosss.domain.repository.ThemeRepository
import com.hitbosss.domain.repository.TutorialRepository
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.domain.repository.UsernameRepository
import com.hitbosss.domain.repository.WhatsNewRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindRankingRepository(impl: RankingRepositoryImpl): RankingRepository

    @Binds
    @Singleton
    abstract fun bindConfigRepository(impl: ConfigRepositoryImpl): ConfigRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindLoginRepository(impl: LoginRepositoryImpl): LoginRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Binds
    @Singleton
    abstract fun bindHitRepository(impl: HitRepositoryImpl): HitRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindMetricsRepository(impl: MetricsRepositoryImpl): MetricsRepository

    @Binds
    @Singleton
    abstract fun bindUsernameRepository(impl: UsernameRepositoryImpl): UsernameRepository

    @Binds
    @Singleton
    abstract fun bindTermsRepository(impl: TermsRepositoryImpl): TermsRepository

    @Binds
    @Singleton
    abstract fun bindProfilePhotoRepository(impl: ProfilePhotoRepositoryImpl): ProfilePhotoRepository

    @Binds
    @Singleton
    abstract fun bindProgressPhotoRepository(impl: ProgressPhotoRepositoryImpl): ProgressPhotoRepository

    @Binds
    @Singleton
    abstract fun bindWhatsNewRepository(impl: WhatsNewRepositoryImpl): WhatsNewRepository

    @Binds
    @Singleton
    abstract fun bindTutorialRepository(impl: TutorialRepositoryImpl): TutorialRepository

    @Binds
    @Singleton
    abstract fun bindThemeRepository(impl: ThemeRepositoryImpl): ThemeRepository

    @Binds
    @Singleton
    abstract fun bindRankingPageRepository(impl: RankingPageRepositoryImpl): RankingPageRepository
}
