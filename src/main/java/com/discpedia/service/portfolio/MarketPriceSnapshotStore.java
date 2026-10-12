package com.discpedia.service.portfolio;

import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MarketPriceSnapshotStore {

	private final MarketPriceSnapshotRepository repository;

	@Transactional
	public boolean store(MarketPriceSnapshotEntity snapshot) {
		if (repository.existsByAladinItemIdAndSnapshotDate(snapshot.getAladinItemId(), snapshot.getSnapshotDate())) {
			return false;
		}
		repository.saveAndFlush(snapshot);
		return true;
	}
}
