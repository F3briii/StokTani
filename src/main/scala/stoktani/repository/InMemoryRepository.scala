package stoktani.repository

import stoktani.domain.{Barang, BatchStok, Distribusi, AlokasiBatch}
import java.time.LocalDate

object InMemoryRepository:

  private var daftarBarang: List[Barang] = List(
    Barang("BRG-001", "Benih Padi Ciherang 5kg", "Benih", 20, 65000.0),
    Barang("BRG-002", "Benih Jagung Hibrida 1kg", "Benih", 15, 85000.0),
    Barang("BRG-003", "Pupuk Urea 50kg", "Pupuk", 10, 115000.0),
    Barang("BRG-004", "Pupuk NPK Phonska 50kg", "Pupuk", 12, 130000.0),
    Barang("BRG-005", "Fungisida Antracol 250g", "Pestisida", 15, 48000.0),
    Barang("BRG-006", "Insektisida Regent 50ml", "Pestisida", 10, 28000.0),
    Barang("BRG-007", "Sprayer Elektrik 16L", "Alat Tani", 5, 450000.0)
  )

  private var daftarBatch: List[BatchStok] = List(
    // Benih Padi (total sisa: 45 -> aman)
    BatchStok("BCH-001", "BRG-001", "PT Sang Hyang Seri", 30, 15, LocalDate.of(2026, 11, 5)),
    BatchStok("BCH-002", "BRG-001", "PT Sang Hyang Seri", 30, 30, LocalDate.of(2026, 11, 20)),
    // Benih Jagung (total sisa: 10 <= min 15 -> KRITIS)
    BatchStok("BCH-003", "BRG-002", "CV Agro Nusantara", 25, 10, LocalDate.of(2026, 11, 10)),
    // Pupuk Urea (total sisa: 8 <= min 10 -> KRITIS)
    BatchStok("BCH-004", "BRG-003", "PT Pupuk Indonesia", 20, 8, LocalDate.of(2026, 11, 12)),
    // Pupuk NPK (total sisa: 35 -> aman)
    BatchStok("BCH-005", "BRG-004", "PT Pupuk Indonesia", 20, 15, LocalDate.of(2026, 11, 15)),
    BatchStok("BCH-006", "BRG-004", "PT Petrokimia Gresik", 20, 20, LocalDate.of(2026, 12, 1)),
    // Fungisida (total sisa: 25 -> aman)
    BatchStok("BCH-007", "BRG-005", "PT Bayer Indonesia", 25, 25, LocalDate.of(2026, 11, 25)),
    // Insektisida (total sisa: 6 <= min 10 -> KRITIS)
    BatchStok("BCH-008", "BRG-006", "PT BASF Indonesia", 20, 6, LocalDate.of(2026, 11, 18)),
    // Sprayer Elektrik (total sisa: 9 -> aman)
    BatchStok("BCH-009", "BRG-007", "CV Tani Makmur", 9, 9, LocalDate.of(2026, 12, 3))
  )

  private var daftarDistribusi: List[Distribusi] = List(
    Distribusi(
      idDistribusi = "DIST-001",
      penerima = "Poktan Sumber Rejeki",
      kodeBarang = "BRG-001",
      jumlahDiminta = 15,
      rincianBatch = List(AlokasiBatch("BCH-001", 15)),
      status = "Diterima",
      tanggalDistribusi = LocalDate.of(2026, 11, 22)
    ),
    Distribusi(
      idDistribusi = "DIST-002",
      penerima = "Poktan Tani Jaya",
      kodeBarang = "BRG-002",
      jumlahDiminta = 15,
      rincianBatch = List(AlokasiBatch("BCH-003", 15)),
      status = "Dikirim",
      tanggalDistribusi = LocalDate.of(2026, 12, 5)
    ),
    Distribusi(
      idDistribusi = "DIST-003",
      penerima = "Poktan Harapan Baru",
      kodeBarang = "BRG-003",
      jumlahDiminta = 12,
      rincianBatch = List(AlokasiBatch("BCH-004", 12)),
      status = "Diproses",
      tanggalDistribusi = LocalDate.of(2026, 12, 10)
    ),
    Distribusi(
      idDistribusi = "DIST-004",
      penerima = "Poktan Subur Makmur",
      kodeBarang = "BRG-006",
      jumlahDiminta = 14,
      rincianBatch = List(AlokasiBatch("BCH-008", 14)),
      status = "Diproses",
      tanggalDistribusi = LocalDate.of(2026, 12, 12)
    )
  )

  def getSemuaBarang: List[Barang] = daftarBarang
  def simpanSemuaBarang(baru: List[Barang]): Unit = daftarBarang = baru

  def getSemuaBatch: List[BatchStok] = daftarBatch
  def simpanSemuaBatch(baru: List[BatchStok]): Unit = daftarBatch = baru

  def getSemuaDistribusi: List[Distribusi] = daftarDistribusi
  def simpanSemuaDistribusi(baru: List[Distribusi]): Unit = daftarDistribusi = baru