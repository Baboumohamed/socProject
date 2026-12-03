package tn.enicar.soc.rest_service.marketplace;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "listing_images")
public class ListingImage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "listing_id", nullable = false)
	private CarListing listing;

	@Column(nullable = false, length = 120)
	private String fileName;

	@Column(nullable = false, length = 60)
	private String mimeType;

	@Column(nullable = false)
	private long sizeBytes;

	@Column(nullable = false)
	private boolean isMain = false;

	@Column(nullable = false)
	private int displayOrder = 0;

	@Column(nullable = false, length = 160)
	private String storageKey;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	protected ListingImage() {
	}

	public ListingImage(CarListing listing, String fileName, String mimeType, long sizeBytes,
			boolean isMain, int displayOrder, String storageKey) {
		this.listing = listing;
		this.fileName = fileName;
		this.mimeType = mimeType;
		this.sizeBytes = sizeBytes;
		this.isMain = isMain;
		this.displayOrder = displayOrder;
		this.storageKey = storageKey;
		this.createdAt = OffsetDateTime.now();
	}

	public void setMain(boolean main) {
		this.isMain = main;
	}

	public Long getId() { return id; }
	public CarListing getListing() { return listing; }
	public String getFileName() { return fileName; }
	public String getMimeType() { return mimeType; }
	public long getSizeBytes() { return sizeBytes; }
	public boolean isMain() { return isMain; }
	public int getDisplayOrder() { return displayOrder; }
	public String getStorageKey() { return storageKey; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
}

