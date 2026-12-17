package stoktani.repository

import stoktani.domain.{Barang, BatchStok, Distribusi}

object InMemoryRepository:
  private var daftarBarang: List[Barang] = List.empty
  private var daftarBatch: List[BatchStok] = List.empty
  private var daftarDistribusi: List[Distribusi] = List.empty
  
  def getSemuaBarang: List[Barang] = daftarBarang
  def simpanSemuaBarang(baru: List[Barang]): Unit = daftarBarang = baru

  def getSemuaBatch: List[BatchStok] = daftarBatch
  def simpanSemuaBatch(baru: List[BatchStok]): Unit = daftarBatch = baru

  def getSemuaDistribusi: List[Distribusi] = daftarDistribusi
  def simpanSemuaDistribusi(baru: List[Distribusi]): Unit = daftarDistribusi = baru