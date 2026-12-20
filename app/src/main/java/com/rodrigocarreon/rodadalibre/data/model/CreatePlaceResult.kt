package com.rodrigocarreon.rodadalibre.data.model

// PUBLISHED: admins and moderators skip the review. PENDING: a moderator has to approve it
enum class CreatePlaceResult { PUBLISHED, PENDING, SESSION_EXPIRED, PHOTO_ERROR, ERROR }
