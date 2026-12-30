# Surefire raporlarını okur, GitHub çalışma özetine tablo ve pipeline sayfasına not yazar.
# Kullanım: perl .github/test-ozeti.pl "Unit Test"
use strict;
use warnings;

my $asama = shift or die "Aşama adı gerekli\n";
my (@satirlar, @kalanlar);
my ($toplam, $kalan, $atlanan) = (0, 0, 0);

sub coz {
    my $metin = shift // '';
    my %isaret = ('lt' => '<', 'gt' => '>', 'quot' => '"', 'apos' => "'", 'amp' => '&');
    $metin =~ s/&#10;/ /g;
    $metin =~ s/&(lt|gt|quot|apos|amp);/$isaret{$1}/g;
    $metin =~ s/\s+/ /g;
    return length $metin > 300 ? substr($metin, 0, 300) . '...' : $metin;
}

for my $dosya (sort glob 'target/surefire-reports/TEST-*.xml') {
    open my $g, '<', $dosya or die "$dosya: $!\n";
    my $xml = do { local $/; <$g> };
    close $g;
    my ($baslik) = $xml =~ /<testsuite\s([^>]*)>/ or next;
    my %b = $baslik =~ /([\w:]+)="([^"]*)"/g;
    (my $ad = $b{name}) =~ s/.*\.//;
    my $hatali = $b{failures} + $b{errors};
    $toplam += $b{tests};
    $kalan += $hatali;
    $atlanan += $b{skipped};
    push @satirlar, sprintf '| %s | %d | %d | %d | %s sn |', $ad, $b{tests}, $b{tests} - $hatali - $b{skipped}, $hatali, $b{time};
    while ($xml =~ /<testcase\s([^>]*[^\/])>(.*?)<\/testcase>/sg) {
        my ($ozellik, $icerik) = ($1, $2);
        next unless $icerik =~ /<(?:failure|error)\b([^>]*)>/;
        my ($mesaj) = $1 =~ /message="([^"]*)"/;
        my ($test) = $ozellik =~ /\bname="([^"]*)"/;
        push @kalanlar, [coz("$ad.$test"), coz($mesaj) || 'mesaj yok'];
    }
}

my $sonuc = @satirlar
    ? sprintf('%d test: %d geçti, %d kaldı, %d atlandı', $toplam, $toplam - $kalan - $atlanan, $kalan, $atlanan)
    : 'Test çalışmadı. Derleme hatası olabilir, aşamanın loguna bakın.';

my $ozet = "## $asama\n\n**$sonuc**\n";
$ozet .= join "\n", "\n| Test dosyası | Test | Geçen | Kalan | Süre |", '|---|---|---|---|---|', @satirlar, '' if @satirlar;
if (@kalanlar) {
    $ozet .= "\n### Kalan testler\n\n";
    for (@kalanlar) {
        (my $mesaj = $_->[1]) =~ s/</&lt;/g;
        $ozet .= "- **$_->[0]:** $mesaj\n";
    }
}
if (my $yol = $ENV{GITHUB_STEP_SUMMARY}) {
    open my $o, '>>', $yol or die "$yol: $!\n";
    print $o $ozet;
    close $o;
}
print "$ozet\n";
print "::error title=$asama kaldı - $_->[0]::$_->[1]\n" for @kalanlar;
print "::", (@satirlar ? 'notice' : 'error'), " title=$asama\::$sonuc\n";
