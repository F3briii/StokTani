package stoktani.repository

import java.time.LocalDate
import stoktani.domain.{Barang, BatchStok, Distribusi}

object InMemoryRepository:
  private var daftarBarang: List[Barang] = List(
    Barang("BRG-01", "Pupuk Urea 50kg", "Pupuk", 50, 140000.0),
    Barang("BRG-02", "Benih Padi Inpari 32", "Benih", 30, 85000.0),
    Barang("BRG-03", "Pestisida Decis 250ml", "Pestisida", 20, 65000.0),
    Barang("BRG-04", "Pupuk NPK Phonska 50kg", "Pupuk", 40, 155000.0)
  )

  private var daftarBatch: List[BatchStok] = List(
    BatchStok("B-01", "BRG-01", 80, LocalDate.of(2026, 11, 1), "PT Pupuk Kaltim"),
    BatchStok("B-02", "BRG-01", 40, LocalDate.of(2026, 11, 15), "CV Tani Makmur"),
    BatchStok("B-03", "BRG-02", 25, LocalDate.of(2026, 11, 10), "PT Sang Hyang Seri"),
    BatchStok("B-04", "BRG-03", 50, LocalDate.of(2026, 11, 20), "PT Bayer Indonesia"),
    BatchStok("B-05", "BRG-04", 35, LocalDate.of(2026, 11, 25), "PT Petrokimia Gresik")
  )

  private var daftarDistribusi: List[Distribusi] = List(
    Distribusi("DST-01", "Kelompok Tani Makmur", "BRG-01", 20, "Diterima"),
    Distribusi("DST-02", "Gapoktan Sumber Rejeki", "BRG-03", 10, "Diproses")
  )

  def getAllBarang: List[Barang] = daftarBarang
  def getAllBatch: List[BatchStok] = daftarBatch
  def getAllDistribusi: List[Distribusi] = daftarDistribusi

  def saveAllBarang(baru: List[Barang]): Unit = daftarBarang = baru
  def saveAllBatch(baru: List[BatchStok]): Unit = daftarBatch = baru
  def saveAllDistribusi(baru: List[Distribusi]): Unit = daftarDistribusi = baru
