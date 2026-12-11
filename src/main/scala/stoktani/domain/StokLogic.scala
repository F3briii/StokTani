package stoktani.domain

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