package stoktani.repository

import stoktani.domain.{Barang, BatchStok, Distribusi}
import java.time.LocalDate

object InMemoryRepository:
  // Data awal disini
  
  def getSemuaBarang: List[Barang] = daftarBarang
  def simpanSemuaBarang(baru: List[Barang]): Unit = daftarBarang = baru

  def getSemuaBatch: List[BatchStok] = daftarBatch
  def simpanSemuaBatch(baru: List[BatchStok]): Unit = daftarBatch = baru

  def getSemuaDistribusi: List[Distribusi] = daftarDistribusi
  def simpanSemuaDistribusi(baru: List[Distribusi]): Unit = daftarDistribusi = baru