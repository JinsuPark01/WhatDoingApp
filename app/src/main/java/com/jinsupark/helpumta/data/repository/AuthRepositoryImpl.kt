package com.jinsupark.helpumta.data.repository

import com.google.firebase.FirebaseNetworkException
import com.jinsupark.helpumta.domain.model.auth.AuthProvider
import com.jinsupark.helpumta.domain.model.auth.User
import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.jinsupark.helpumta.domain.model.auth.AuthError
import com.jinsupark.helpumta.domain.model.auth.AuthException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : AuthRepository {

    override suspend fun emailLogin(email: String, password: String): Result<User> {
        return try {
            val result = firebaseAuth
                .signInWithEmailAndPassword(email, password)
                .await()

            val firebaseUser = result.user
                ?: return Result.failure(Exception("유저 정보를 가져올 수 없습니다"))

            Result.success(
                User(
                    uid = firebaseUser.uid,
                    email = firebaseUser.email ?: ""
                )
            )
        } catch (e: Exception) {
            Result.failure(AuthException(e.toAuthError()))
        }
    }

    override suspend fun signUp(
        email: String,
        password: String,
        nickname: String
    ): Result<User> {
        return try {
            val result = firebaseAuth
                .createUserWithEmailAndPassword(email, password)
                .await()

            val firebaseUser = result.user
                ?: return Result.failure(Exception("회원가입에 실패했습니다"))

            // 닉네임을 displayName으로 설정
            val profileUpdate = userProfileChangeRequest {
                displayName = nickname
            }
            firebaseUser.updateProfile(profileUpdate).await()

            Result.success(
                User(
                    uid = firebaseUser.uid,
                    email = firebaseUser.email ?: ""
                )
            )
        } catch (e: Exception) {
            Result.failure(AuthException(e.toAuthError()))
        }
    }

    override suspend fun googleLogin(idToken: String): Result<User> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = firebaseAuth.signInWithCredential(credential).await()

            val firebaseUser = result.user
                ?: return Result.failure(Exception("구글 로그인에 실패했습니다"))

            Result.success(
                User(
                    uid = firebaseUser.uid,
                    email = firebaseUser.email ?: ""
                )
            )
        } catch (e: Exception) {
            Result.failure(AuthException(e.toAuthError()))
        }
    }

    override fun getCurrentUserId(): String? = firebaseAuth.currentUser?.uid

    override fun getCurrentUserName(): String? {
        val user = firebaseAuth.currentUser ?: return null
        // displayName은 null이 아니라 ""로 올 수도 있다 → 빈 값도 폴백 대상
        // (닉네임 원본이라 빈 이름이 기록·users로 복사되면 안 됨)
        return user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
    }

    override fun getCurrentUserEmail(): String? {
        return firebaseAuth.currentUser?.email
    }

    override suspend fun updateDisplayName(name: String): Result<Unit> {
        return try {
            val user = firebaseAuth.currentUser
                ?: return Result.failure(Exception("로그인 상태가 아닙니다"))
            // 최상위 displayName은 최초 가입 때만 자동으로 채워지고 구글 재로그인으로 덮이지 않는다 (실기기 확인 2026.11.21).
            user.updateProfile(userProfileChangeRequest { displayName = name }).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun logout() {
        firebaseAuth.signOut()
    }

    override fun getAuthProvider(): AuthProvider {
        val user = firebaseAuth.currentUser ?: return AuthProvider.UNKNOWN
        return when {
            user.providerData.any { it.providerId == "google.com" } -> AuthProvider.GOOGLE
            user.providerData.any { it.providerId == "password" } -> AuthProvider.EMAIL
            else -> AuthProvider.UNKNOWN
        }
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        return try {
            val user = firebaseAuth.currentUser
                ?: return Result.failure(Exception("로그인 상태가 아닙니다"))
            val email = user.email
                ?: return Result.failure(Exception("이메일 정보를 가져올 수 없습니다"))

            val credential = EmailAuthProvider.getCredential(email, password)
            user.reauthenticate(credential).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun reauthenticateWithGoogle(idToken: String): Result<Unit> {
        return try {
            val user = firebaseAuth.currentUser
                ?: return Result.failure(Exception("로그인 상태가 아닙니다"))

            val credential = GoogleAuthProvider.getCredential(idToken, null)
            user.reauthenticate(credential).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteAccount(): Result<Unit> {
        return try {
            val user = firebaseAuth.currentUser
                ?: return Result.failure(Exception("로그인 상태가 아닙니다"))
            user.delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

private fun Exception.toAuthError(): AuthError = when (this) {
    is FirebaseAuthWeakPasswordException -> AuthError.WEAK_PASSWORD
    is FirebaseAuthInvalidCredentialsException -> AuthError.INVALID_CREDENTIAL
    is FirebaseAuthInvalidUserException -> AuthError.INVALID_CREDENTIAL  // 보안상 합침
    is FirebaseAuthUserCollisionException -> AuthError.EMAIL_ALREADY_IN_USE
    is FirebaseNetworkException -> AuthError.NETWORK
    else -> AuthError.UNKNOWN
}