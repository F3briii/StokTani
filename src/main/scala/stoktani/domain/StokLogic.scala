package stoktani.domain

import java.time.LocalDate

object StokLogic:

  def hitungTotalStok(kodeBarang: String, batches: List[BatchStok]): Int =
    batches
      .filter(_.kodeBarang == kodeBarang)
      .foldLeft(0)((akumulasi, batch) => akumulasi + batch.jumlahTersisa)

  def saringBarang(daftar: List[Barang], predikat: Barang => Boolean): List[Barang] =
    daftar.filter(predikat)

  def filterNama(kataKunci: String): Barang => Boolean =
    b => kataKunci.trim.isEmpty || b.nama.toLowerCase.contains(kataKunci.trim.toLowerCase)

  def filterKategori(kategori: String): Barang => Boolean =
    b => kategori.trim.isEmpty || kategori.equalsIgnoreCase("Semua") || b.kategori.equalsIgnoreCase(kategori)

  def tambahBarangBaru(daftar: List[Barang], barangBaru: Barang): Either[String, List[Barang]] =
    if barangBaru.kode.trim.isEmpty then
      Left("Kode barang tidak boleh kosong.")
    else if daftar.exists(_.kode.equalsIgnoreCase(barangBaru.kode)) then
      Left(s"Kode barang '${barangBaru.kode}' sudah terdaftar.")
    else if barangBaru.nama.trim.isEmpty then
      Left("Nama barang tidak boleh kosong.")
    else
      Right(daftar :+ barangBaru)

  def perbaruiBarang(daftar: List[Barang], kode: String, barangUpdate: Barang): Either[String, List[Barang]] =
    val indeks = daftar.indexWhere(_.kode.equalsIgnoreCase(kode))
    if indeks < 0 then
      Left(s"Barang dengan kode '$kode' tidak ditemukan.")
    else if barangUpdate.nama.trim.isEmpty then
      Left("Nama barang tidak boleh kosong.")
    else
      val dataFinal = barangUpdate.copy(kode = daftar(indeks).kode)
      Right(daftar.updated(indeks, dataFinal))

  def hapusBarangByKode(daftar: List[Barang], kode: String): Either[String, List[Barang]] =
    if !daftar.exists(_.kode.equalsIgnoreCase(kode)) then
      Left(s"Barang dengan kode '$kode' tidak ditemukan.")
    else
      Right(daftar.filterNot(_.kode.equalsIgnoreCase(kode)))

  def validasiJumlahMasuk(jumlahStr: String): Either[String, Int] =
    jumlahStr.trim.toIntOption match
      case Some(n) if n > 0 => Right(n)
      case _                => Left("Jumlah stok masuk harus berupa angka bulat lebih dari 0.")

  def buatBatchBaru(
    batchLama: List[BatchStok],
    kodeBarang: String,
    pemasok: String,
    jumlah: Int,
    tanggal: LocalDate
  ): BatchStok =
    val nomorUrut = batchLama.size + 1
    val kodeBatch = f"BCH-$nomorUrut%03d"
    BatchStok(
      kodeBatch = kodeBatch,
      kodeBarang = kodeBarang,
      pemasok = pemasok.trim,
      jumlahMasuk = jumlah,
      jumlahTersisa = jumlah,
      tanggalMasuk = tanggal
    )