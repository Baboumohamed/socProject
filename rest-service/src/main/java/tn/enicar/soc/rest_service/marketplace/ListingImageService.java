package tn.enicar.soc.rest_service.marketplace;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import tn.enicar.soc.rest_service.user.UserAccount;

@Service
public class ListingImageService {

	private static final long MAX_BYTES = 5L * 1024 * 1024;
	private static final int MAX_IMAGES_PER_LISTING = 8;

	private final ListingImageRepository images;
	private final CarListingRepository listings;
	private final Path storageDir;

	public ListingImageService(ListingImageRepository images, CarListingRepository listings,
			@Value("${AUTOINSPECT_LISTING_STORAGE_DIR:${autoinspect.listings.storage-dir:${java.io.tmpdir}/autoinspect-listings}}") String storageDir)
			throws IOException {
		this.images = images;
		this.listings = listings;
		this.storageDir = Path.of(storageDir).toAbsolutePath().normalize();
		Files.createDirectories(this.storageDir);
	}

	@Transactional
	public ListingImage upload(UserAccount seller, Long listingId, MultipartFile file, boolean makeMain) {
		CarListing listing = listings.findByIdAndVehicle_Owner_Id(listingId, seller.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
		if (file == null || file.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image file is empty");
		}
		if (file.getSize() > MAX_BYTES) {
			throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Image exceeds 5 MB limit");
		}
		byte[] bytes;
		try {
			bytes = file.getBytes();
		} catch (IOException ex) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Failed to read image", ex);
		}
		return storeBytes(listing, file.getOriginalFilename(), bytes, makeMain);
	}

	@Transactional
	public ListingImage storeBytes(CarListing listing, String originalName, byte[] bytes, boolean makeMain) {
		if (bytes.length > MAX_BYTES) {
			throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Image exceeds 5 MB limit");
		}
		long count = images.countByListing_Id(listing.getId());
		if (count >= MAX_IMAGES_PER_LISTING) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Maximum 8 images allowed per listing");
		}
		String mime = detectImageMime(bytes);
		if (mime == null) {
			throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
					"Only JPEG, PNG, and WebP images are allowed");
		}
		String key = UUID.randomUUID().toString();
		Path target = storageDir.resolve(key).normalize();
		if (!target.startsWith(storageDir)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid storage key");
		}
		try {
			Files.write(target, bytes);
		} catch (IOException ex) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store listing image", ex);
		}

		List<ListingImage> existing = images.findAllByListing_IdOrderByIsMainDescDisplayOrderAscIdAsc(listing.getId());
		boolean shouldBeMain = makeMain || existing.isEmpty();
		if (shouldBeMain) {
			existing.forEach(img -> img.setMain(false));
		}
		String cleanName = (originalName == null || originalName.isBlank()) ? "photo.png"
				: Path.of(originalName).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
		if (cleanName.length() > 110) cleanName = cleanName.substring(0, 110);
		return images.save(new ListingImage(listing, cleanName, mime, bytes.length, shouldBeMain, (int) count, key));
	}

	@Transactional
	public void setMain(UserAccount seller, Long listingId, Long imageId) {
		listings.findByIdAndVehicle_Owner_Id(listingId, seller.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
		List<ListingImage> all = images.findAllByListing_IdOrderByIsMainDescDisplayOrderAscIdAsc(listingId);
		ListingImage target = all.stream().filter(i -> i.getId().equals(imageId)).findFirst()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found"));
		all.forEach(i -> i.setMain(i.getId().equals(target.getId())));
	}

	@Transactional
	public void delete(UserAccount seller, Long listingId, Long imageId) {
		listings.findByIdAndVehicle_Owner_Id(listingId, seller.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
		ListingImage img = images.findByIdAndListing_Id(imageId, listingId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found"));
		boolean wasMain = img.isMain();
		String key = img.getStorageKey();
		images.delete(img);
		images.flush();
		try {
			Files.deleteIfExists(storageDir.resolve(key).normalize());
		} catch (IOException ignored) {
		}
		if (wasMain) {
			images.findAllByListing_IdOrderByIsMainDescDisplayOrderAscIdAsc(listingId).stream()
					.findFirst().ifPresent(first -> first.setMain(true));
		}
	}

	@Transactional
	public void deleteAllForListing(Long listingId) {
		List<ListingImage> existing = images.findAllByListing_IdOrderByIsMainDescDisplayOrderAscIdAsc(listingId);
		if (existing.isEmpty()) {
			return;
		}
		List<String> keys = existing.stream().map(ListingImage::getStorageKey).toList();
		images.deleteAll(existing);
		images.flush();
		for (String key : keys) {
			Path target = storageDir.resolve(key).normalize();
			if (target.startsWith(storageDir)) {
				try {
					Files.deleteIfExists(target);
				} catch (IOException ignored) {
				}
			}
		}
	}

	@Transactional(readOnly = true)
	public ImageContent loadPublic(Long listingId, Long imageId) {
		ListingImage img = images.findByIdAndListing_Id(imageId, listingId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found"));
		Path target = storageDir.resolve(img.getStorageKey()).normalize();
		if (!target.startsWith(storageDir) || !Files.exists(target)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image file missing");
		}
		try {
			return new ImageContent(img.getMimeType(), Files.readAllBytes(target));
		} catch (IOException ex) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read image", ex);
		}
	}

	public void ensureBytesOnDisk(ListingImage img, byte[] fallbackBytes) {
		Path target = storageDir.resolve(img.getStorageKey()).normalize();
		if (target.startsWith(storageDir) && !Files.exists(target)) {
			try {
				Files.write(target, fallbackBytes);
			} catch (IOException ignored) {
			}
		}
	}

	public static String detectImageMime(byte[] bytes) {
		if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
			return "image/jpeg";
		}
		if (bytes.length >= 8 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G'
				&& bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
			return "image/png";
		}
		if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
				&& bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
			return "image/webp";
		}
		return null;
	}

	public record ImageContent(String mimeType, byte[] bytes) {}
}

