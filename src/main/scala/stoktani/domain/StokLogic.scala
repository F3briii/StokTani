package stoktani.domain

import java.time.LocalDate

object StokLogic {

  //pure function
  def totalStokBarang(kodeBarang: String, batches: List[BatchStok]): Int =
    batches.filter(_.kodeBarang == kodeBarang).map(_.jumlah).foldLeft(0)(_ + _)

  //First-Class Function
  val stokMenipis: (Int, Int) => Boolean = (stokTotal, stokMin) => stokTotal <= stokMin
  val hitungNilai: (Int, Double) => Double = (stokTotal, harga) => stokTotal * harga

  //groupBy + foldLeft
  case class RekapKategori(kategori: String, jumlahJenis: Int, totalStok: Int, totalNilai: Double)

  def rekapPerKategori(
    daftarBarang: List[Barang],
    daftarBatch: List[BatchStok],
    fnNilai: (Int, Double) => Double
  ): List[RekapKategori] = daftarBarang.groupBy(_.kategori)
      .map { case (kategori, items) =>
        val totalStok = items.map(b => totalStokBarang(b.kode, daftarBatch)).foldLeft(0)(_ + _)
        val totalNilai = items
          .map(b => fnNilai(totalStokBarang(b.kode, daftarBatch), b.harga))
          .foldLeft(0.0)(_ + _)
        RekapKategori(kategori, items.size, totalStok, totalNilai)
      }
      .toList.sortBy(_.kategori)

  //Function Chaining: filter -> sortBy -> map -> take
  case class InfoBarangKritis(
    kode: String,
    nama: String,
    kategori: String,
    stokSaatIni: Int,
    stokMinimum: Int,
    nilaiPersediaan: Double
  )

  def daftarBarangKritis(
    daftarBarang: List[Barang],
    daftarBatch: List[BatchStok],
    fnKritis: (Int, Int) => Boolean,
    fnNilai: (Int, Double) => Double,
    limit: Int = 10
  ): List[InfoBarangKritis] =
    daftarBarang
      .filter(b => fnKritis(totalStokBarang(b.kode, daftarBatch), b.stokMinimum))
      .sortBy(b => totalStokBarang(b.kode, daftarBatch))
      .map { b =>
        val stok = totalStokBarang(b.kode, daftarBatch)
        InfoBarangKritis(b.kode, b.nama, b.kategori, stok, b.stokMinimum, fnNilai(stok, b.harga))
      }
      .take(limit)
}package stoktani.domain

import java.time.LocalDate

object StokLogic:

    // 1. Menghitung total stok barang dari seluruh batch menggunakan filter & foldLeft
  def hitungTotalStok(kodeBarang: String, batches: List[BatchStok]): Int =
    batches
      .filter(_.kodeBarang == kodeBarang)
      .foldLeft(0)((akumulasi, batch) => akumulasi + batch.jumlahTersisa)

  // 2. Higher-Order Function (HOF) untuk menyaring barang berdasarkan predikat dinamis
  def saringBarang(daftar: List[Barang], predikat: Barang => Boolean): List[Barang] =
    daftar.filter(predikat)

  // Predikat-predikat yang bisa dikombinasikan ke saringBarang
  def filterNama(kataKunci: String): Barang => Boolean =
    b => kataKunci.trim.isEmpty || b.nama.toLowerCase.contains(kataKunci.trim.toLowerCase)

  def filterKategori(kategori: String): Barang => Boolean =
    b => kategori.trim.isEmpty || kategori.equalsIgnoreCase("Semua") || b.kategori.equalsIgnoreCase(kategori)

  // 3. CRUD Master Barang secara Immutable
  def tambahBarangBaru(daftar: List[Barang], barangBaru: Barang): Either[String, List[Barang]] =
    if daftar.exists(_.kode.equalsIgnoreCase(barangBaru.kode)) then
      Left(s"Kode barang '${barangBaru.kode}' sudah terdaftar.")
    else if barangBaru.nama.trim.isEmpty then
      Left("Nama barang tidak boleh kosong.")
    else
      Right(daftar :+ barangBaru)

  def perbaruiBarang(daftar: List[Barang], kode: String, dataUpdate: Barang): Either[String, List[Barang]] =
    if !daftar.exists(_.kode == kode) then
      Left(s"Barang dengan kode '$kode' tidak ditemukan.")
    else
      Right(daftar.map(b => if b.kode == kode then dataUpdate.copy(kode = kode) else b))

  def hapusBarangByKode(daftar: List[Barang], kode: String): Either[String, List[Barang]] =
    if !daftar.exists(_.kode == kode) then
      Left(s"Barang dengan kode '$kode' tidak ditemukan.")
    else
      Right(daftar.filterNot(_.kode == kode))

  // 4. Function Composition (andThen) untuk validasi input Stok Masuk
  val bersihkanInput: String => String = _.trim

  val parseKeInt: String => Either[String, Int] = str =>
    str.toIntOption.toRight("Jumlah stok harus berupa angka bulat.")

  val validasiPositif: Either[String, Int] => Either[String, Int] =
    _.flatMap(n => if n > 0 then Right(n) else Left("Jumlah stok masuk harus lebih dari 0."))

  // Rangkaian pipeline validasi
  val validasiJumlahMasuk: String => Either[String, Int] =
    bersihkanInput andThen parseKeInt andThen validasiPositif

  // Membuat batch baru secara murni (tanggal dipassing sebagai parameter agar tetap pure)
  def buatBatchBaru(
    daftarBatch: List[BatchStok],
    kodeBarang: String,
    pemasok: String,
    jumlah: Int,
    tanggal: LocalDate
  ): BatchStok =
    val nomorUrut = daftarBatch.size + 1
    val idBaru = f"B-$nomorUrut%03d"
    BatchStok(
      idBatch = idBaru,
      kodeBarang = kodeBarang,
      pemasok = pemasok.trim,
      jumlahAwal = jumlah,
      jumlahTersisa = jumlah,
      tanggalMasuk = tanggal
    )