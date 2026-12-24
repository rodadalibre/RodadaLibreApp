package com.rodrigocarreon.rodadalibre.data.model

// PUBLISHED: admins and moderators skip the review. PENDING: a moderator has to approve it
// FORBIDDEN: the place can only be edited by who created it or an admin
enum class CreatePlaceResult { PUBLISHED, PENDING, SESSION_EXPIRED, FORBIDDEN, PHOTO_ERROR, ERROR }
