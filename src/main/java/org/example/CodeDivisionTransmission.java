package org.example;

import java.util.Arrays;

public class CodeDivisionTransmission {

    public static void main(String[] args) {

        final String[] messages = {"GOD", "CAT", "HAM", "SUN"};
        final char[] transmitterNames = {'A', 'B', 'C', 'D'};

        final int chipSequenceLength = 8;
        int[][] orthoCodes = generateOrthogonalSet(chipSequenceLength);

        double[][] transmitted = new double[messages.length][];
        int longestTransmission = 0;

        for (int idx = 0; idx < messages.length; idx++) {
            int[] binaryData = messageToBinary(messages[idx]);
            transmitted[idx] = encodeWithOrthoCode(binaryData, orthoCodes[idx]);

            if (transmitted[idx].length > longestTransmission) {
                longestTransmission = transmitted[idx].length;
            }
        }

        // Создаем единый канал
        double[] channel = new double[longestTransmission];

        // Все передатчики отправляют одновременно
        for (int idx = 0; idx < transmitted.length; idx++) {
            double[] signal = transmitted[idx];
            int codeLen = orthoCodes[idx].length;

            // Если сигнал короче, дополняем нулевыми данными
            if (signal.length < longestTransmission) {
                double[] padded = Arrays.copyOf(signal, longestTransmission);
                int missingBits = (longestTransmission - signal.length) / codeLen;

                for (int bit = 0; bit < missingBits; bit++) {
                    int position = signal.length + bit * codeLen;
                    for (int chip = 0; chip < codeLen; chip++) {
                        padded[position + chip] = -orthoCodes[idx][chip];
                    }
                }
                signal = padded;
            }

            // Накладываем сигнал на канал
            for (int pos = 0; pos < longestTransmission; pos++) {
                channel[pos] += signal[pos];
            }
        }

        // Демодуляция для каждого приемника
        System.out.println("Результаты демодуляции CDMA:");
        System.out.println("-----------------------------");

        for (int receiver = 0; receiver < messages.length; receiver++) {
            int[] demodulated = demodulateSignal(channel, orthoCodes[receiver]);
            String result = binaryToMessage(demodulated);
            System.out.printf("Приемник %c: '%s' -> '%s'%n",
                    transmitterNames[receiver], messages[receiver], result);
        }

        // Отображение ортогональных последовательностей
        displayOrthoCodes(transmitterNames, orthoCodes);
    }

    private static int[][] generateOrthogonalSet(int n) {
        if (Integer.bitCount(n) != 1) {
            throw new RuntimeException("Требуется степень двойки: " + n);
        }

        int[][] sequences = new int[n][n];
        sequences[0][0] = 1;

        for (int block = 1; block < n; block <<= 1) {
            for (int r = 0; r < block; r++) {
                for (int c = 0; c < block; c++) {
                    int current = sequences[r][c];
                    sequences[r + block][c] = current;
                    sequences[r][c + block] = current;
                    sequences[r + block][c + block] = -current;
                }
            }
        }

        return sequences;
    }

    private static int[] messageToBinary(String msg) {
        int totalBits = msg.length() * 8;
        int[] binaryStream = new int[totalBits];
        int streamPos = 0;

        for (int charIdx = 0; charIdx < msg.length(); charIdx++) {
            char current = msg.charAt(charIdx);
            for (int bitPos = 7; bitPos >= 0; bitPos--) {
                binaryStream[streamPos++] = (current >> bitPos) & 0x01;
            }
        }

        return binaryStream;
    }

    private static double[] encodeWithOrthoCode(int[] bits, int[] orthoCode) {
        int outputLength = bits.length * orthoCode.length;
        double[] encoded = new double[outputLength];

        for (int bitIdx = 0; bitIdx < bits.length; bitIdx++) {
            int symbol = bits[bitIdx] == 1 ? 1 : -1;
            int startPos = bitIdx * orthoCode.length;

            for (int chipIdx = 0; chipIdx < orthoCode.length; chipIdx++) {
                encoded[startPos + chipIdx] = symbol * orthoCode[chipIdx];
            }
        }

        return encoded;
    }

    private static int[] demodulateSignal(double[] signal, int[] orthoCode) {
        int bitsCount = signal.length / orthoCode.length;
        int[] recoveredBits = new int[bitsCount];

        for (int bitIdx = 0; bitIdx < bitsCount; bitIdx++) {
            double accumulator = 0.0;
            int offset = bitIdx * orthoCode.length;

            for (int chipIdx = 0; chipIdx < orthoCode.length; chipIdx++) {
                accumulator += signal[offset + chipIdx] * orthoCode[chipIdx];
            }

            recoveredBits[bitIdx] = accumulator > 0.0 ? 1 : 0;
        }

        return recoveredBits;
    }

    private static String binaryToMessage(int[] binaryData) {
        StringBuilder messageBuilder = new StringBuilder();

        for (int byteStart = 0; byteStart < binaryData.length; byteStart += 8) {
            int charCode = 0;
            for (int bitOffset = 0; bitOffset < 8; bitOffset++) {
                charCode = (charCode << 1) | binaryData[byteStart + bitOffset];
            }
            messageBuilder.append((char) charCode);
        }

        return messageBuilder.toString();
    }

    private static void displayOrthoCodes(char[] names, int[][] codes) {
        System.out.println("\nОртогональные последовательности:");
        for (int i = 0; i < Math.min(names.length, codes.length); i++) {
            System.out.print("Т" + names[i] + ": ");
            for (int chip : codes[i]) {
                System.out.print(chip > 0 ? "[+]" : "[-]");
            }
            System.out.println();
        }
    }
}