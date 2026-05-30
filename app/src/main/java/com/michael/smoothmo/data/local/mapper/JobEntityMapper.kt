package com.michael.smoothmo.data.local.mapper

import com.michael.smoothmo.data.local.db.VideoJobEntity
import com.michael.smoothmo.domain.model.VideoJob

object JobEntityMapper {
    fun toDomain(entity: VideoJobEntity): VideoJob {
        return VideoJob(
            id = entity.id,
            inputUri = entity.inputUri,
            outputUri = entity.outputUri,
            config = entity.config,
            status = entity.status,
            progress = entity.progress,
            timestamp = entity.timestamp
        )
    }

    fun toEntity(domain: VideoJob): VideoJobEntity {
        return VideoJobEntity(
            id = domain.id,
            inputUri = domain.inputUri,
            outputUri = domain.outputUri,
            config = domain.config,
            status = domain.status,
            progress = domain.progress,
            timestamp = domain.timestamp
        )
    }
}
