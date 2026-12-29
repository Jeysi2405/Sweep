package com.jeysi.sweep.data.local

import com.jeysi.sweep.data.model.CleanupStats
import com.jeysi.sweep.data.model.DecisionStatus
import com.jeysi.sweep.data.model.PhotoItem

interface SweepStateStore {
  fun getDecisions(): Map<Long, DecisionStatus>
  fun setDecision(mediaId: Long, status: DecisionStatus)
  fun clearDecision(mediaId: Long)
  fun removeDecisions(mediaIds: Collection<Long>)
  fun clearAllKept()
  fun pruneMissingDecisions(liveIds: Set<Long>)
  fun recordDeletedItems(items: List<PhotoItem>)
  fun getLifetimeStats(): CleanupStats
  fun resetLifetimeStats()
}
