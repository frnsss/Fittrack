const FTQR = (() => {
    const EXP = new Uint8Array(512);
    const LOG = new Uint8Array(256);
    {
        let x = 1;
        for (let i = 0; i < 255; i++) {
            EXP[i] = x;
            LOG[x] = i;
            x <<= 1;
            if (x & 0x100) x ^= 0x11d;
        }
        for (let i = 255; i < 512; i++) EXP[i] = EXP[i - 255];
    }

    const gfMul = (a, b) => (a === 0 || b === 0 ? 0 : EXP[LOG[a] + LOG[b]]);

    const rsGeneratorPoly = (degree) => {
        let poly = [1];
        for (let i = 0; i < degree; i++) {
            const next = new Array(poly.length + 1).fill(0);
            const factor = EXP[i];
            for (let j = 0; j < poly.length; j++) {
                next[j] ^= poly[j];
                next[j + 1] ^= gfMul(poly[j], factor);
            }
            poly = next;
        }
        return poly;
    };

    const rsRemainder = (data, ecLen) => {
        const gen = rsGeneratorPoly(ecLen);
        const res = new Uint8Array(data.length + ecLen);
        res.set(data);
        for (let i = 0; i < data.length; i++) {
            const coef = res[i];
            if (coef !== 0) {
                for (let j = 0; j < gen.length; j++) {
                    res[i + j] ^= gfMul(gen[j], coef);
                }
            }
        }
        return res.slice(data.length);
    };

    const VERSIONS = [
        null,
        { cap: 14,  data: 16,  ec: 10, blocks: [[1, 16]],          align: [],           rem: 0 },
        { cap: 26,  data: 28,  ec: 16, blocks: [[1, 28]],          align: [6, 18],      rem: 7 },
        { cap: 42,  data: 44,  ec: 26, blocks: [[1, 44]],          align: [6, 22],      rem: 7 },
        { cap: 62,  data: 64,  ec: 18, blocks: [[2, 32]],          align: [6, 26],      rem: 7 },
        { cap: 84,  data: 86,  ec: 24, blocks: [[2, 43]],          align: [6, 30],      rem: 7 },
        { cap: 106, data: 108, ec: 16, blocks: [[4, 27]],          align: [6, 34],      rem: 7 },
        { cap: 122, data: 124, ec: 18, blocks: [[4, 31]],          align: [6, 22, 38],  rem: 0 },
        { cap: 152, data: 154, ec: 22, blocks: [[2, 38], [2, 39]], align: [6, 24, 42],  rem: 0 },
        { cap: 180, data: 182, ec: 22, blocks: [[3, 36], [2, 37]], align: [6, 26, 46],  rem: 0 },
        { cap: 213, data: 216, ec: 26, blocks: [[4, 43], [1, 44]], align: [6, 28, 50],  rem: 0 },
    ];

    const FORMAT_M = [0x5412, 0x5125, 0x5e7c, 0x5b4b, 0x45f9, 0x40ce, 0x4f97, 0x4aa0];
    const VERSION_BITS = { 7: 0x7c94, 8: 0x85bc, 9: 0x9a99, 10: 0xa4d3 };

    const encodeData = (bytes, ver) => {
        const spec = VERSIONS[ver];
        const bits = [];
        const pushBits = (val, len) => {
            for (let i = len - 1; i >= 0; i--) bits.push((val >> i) & 1);
        };

        pushBits(0b0100, 4);

        pushBits(bytes.length, ver <= 9 ? 8 : 16);
        for (let i = 0; i < bytes.length; i++) pushBits(bytes[i], 8);

        const totalDataBits = spec.data * 8;
        const termLen = Math.min(4, totalDataBits - bits.length);
        pushBits(0, termLen);
        while (bits.length % 8 !== 0) bits.push(0);

        const codewords = new Uint8Array(spec.data);
        for (let i = 0; i < bits.length; i += 8) {
            let b = 0;
            for (let j = 0; j < 8; j++) b = (b << 1) | bits[i + j];
            codewords[i >> 3] = b;
        }
        const pads = [0xec, 0x11];
        for (let i = bits.length >> 3, p = 0; i < spec.data; i++, p ^= 1) {
            codewords[i] = pads[p];
        }

        const dataBlocks = [];
        const ecBlocks = [];
        let offset = 0;
        for (const [count, len] of spec.blocks) {
            for (let c = 0; c < count; c++) {
                const blk = codewords.slice(offset, offset + len);
                offset += len;
                dataBlocks.push(blk);
                ecBlocks.push(rsRemainder(blk, spec.ec));
            }
        }

        const outBits = [];
        const maxDataLen = Math.max(...dataBlocks.map(b => b.length));
        for (let i = 0; i < maxDataLen; i++) {
            for (const blk of dataBlocks) {
                if (i < blk.length) pushByte(outBits, blk[i]);
            }
        }
        for (let i = 0; i < spec.ec; i++) {
            for (const blk of ecBlocks) pushByte(outBits, blk[i]);
        }
        for (let i = 0; i < spec.rem; i++) outBits.push(0);
        return outBits;
    };

    const pushByte = (arr, byte) => {
        for (let i = 7; i >= 0; i--) arr.push((byte >> i) & 1);
    };

    const buildMatrix = (ver, stream) => {
        const size = ver * 4 + 17;
        const mod = Array.from({ length: size }, () => new Int8Array(size));
        const isFn = Array.from({ length: size }, () => new Uint8Array(size));

        const setFn = (r, c, v) => {
            if (r >= 0 && r < size && c >= 0 && c < size) {
                mod[r][c] = v ? 1 : 0;
                isFn[r][c] = 1;
            }
        };

        const placeFinder = (r0, c0) => {
            for (let dr = -1; dr <= 7; dr++) {
                for (let dc = -1; dc <= 7; dc++) {
                    const inOuter = dr >= 0 && dr <= 6 && dc >= 0 && dc <= 6;
                    const dark = inOuter && (
                        dr === 0 || dr === 6 || dc === 0 || dc === 6 ||
                        (dr >= 2 && dr <= 4 && dc >= 2 && dc <= 4)
                    );
                    setFn(r0 + dr, c0 + dc, dark ? 1 : 0);
                }
            }
        };

        placeFinder(0, 0);
        placeFinder(0, size - 7);
        placeFinder(size - 7, 0);

        for (let i = 8; i < size - 8; i++) {
            setFn(6, i, (i & 1) === 0 ? 1 : 0);
            setFn(i, 6, (i & 1) === 0 ? 1 : 0);
        }

        setFn(size - 8, 8, 1);

        const coords = VERSIONS[ver].align;
        for (let i = 0; i < coords.length; i++) {
            for (let j = 0; j < coords.length; j++) {
                const r = coords[i], c = coords[j];
                if (isFn[r][c]) continue;
                for (let dr = -2; dr <= 2; dr++) {
                    for (let dc = -2; dc <= 2; dc++) {
                        const dark = Math.max(Math.abs(dr), Math.abs(dc)) !== 1;
                        setFn(r + dr, c + dc, dark ? 1 : 0);
                    }
                }
            }
        }

        for (let i = 0; i < 9; i++) {
            if (i !== 6) {
                setFn(8, i, 0);
                setFn(i, 8, 0);
            }
        }
        for (let i = 0; i < 8; i++) {
            setFn(8, size - 1 - i, 0);
            if (i < 7) setFn(size - 1 - i, 8, 0);
        }

        if (ver >= 7) {
            const vBits = VERSION_BITS[ver];
            for (let i = 0; i < 18; i++) {
                const bit = (vBits >> i) & 1;
                const a = Math.floor(i / 3);
                const b = size - 11 + (i % 3);
                setFn(a, b, bit);
                setFn(b, a, bit);
            }
        }

        let bitIdx = 0;
        let up = true;
        for (let right = size - 1; right >= 1; right -= 2) {
            if (right === 6) right = 5;
            for (let step = 0; step < size; step++) {
                const r = up ? size - 1 - step : step;
                for (let k = 0; k < 2; k++) {
                    const c = right - k;
                    if (!isFn[r][c]) {
                        mod[r][c] = bitIdx < stream.length ? stream[bitIdx++] : 0;
                    }
                }
            }
            up = !up;
        }

        return { size, mod, isFn };
    };

    const maskFn = (m, r, c) => {
        switch (m) {
            case 0: return (r + c) % 2 === 0;
            case 1: return r % 2 === 0;
            case 2: return c % 3 === 0;
            case 3: return (r + c) % 3 === 0;
            case 4: return (Math.floor(r / 2) + Math.floor(c / 3)) % 2 === 0;
            case 5: return ((r * c) % 2) + ((r * c) % 3) === 0;
            case 6: return (((r * c) % 2) + ((r * c) % 3)) % 2 === 0;
            case 7: return (((r + c) % 2) + ((r * c) % 3)) % 2 === 0;
            default: return false;
        }
    };

    const applyMaskAndFormat = (size, baseMod, isFn, maskId) => {
        const grid = baseMod.map((row, r) => row.map((v, c) => (!isFn[r][c] && maskFn(maskId, r, c) ? v ^ 1 : v)));
        const fmt = FORMAT_M[maskId];
        for (let i = 0; i <= 5; i++) {
            const bit = (fmt >> i) & 1;
            grid[8][i] = bit;
            grid[size - 1 - i][8] = bit;
        }
        grid[8][7] = (fmt >> 6) & 1;
        grid[size - 7][8] = (fmt >> 6) & 1;
        grid[8][8] = (fmt >> 7) & 1;
        grid[8][size - 8] = (fmt >> 7) & 1;
        grid[7][8] = (fmt >> 8) & 1;
        grid[8][size - 7] = (fmt >> 8) & 1;
        for (let i = 9; i <= 14; i++) {
            const bit = (fmt >> i) & 1;
            grid[14 - i][8] = bit;
            grid[8][size - 15 + i] = bit;
        }
        return grid;
    };

    const penaltyScore = (grid) => {
        const n = grid.length;
        let score = 0;

        for (let r = 0; r < n; r++) {
            let run = 1;
            for (let c = 1; c < n; c++) {
                if (grid[r][c] === grid[r][c - 1]) {
                    run++;
                    if (run === 5) score += 3;
                    else if (run > 5) score += 1;
                } else run = 1;
            }
        }
        for (let c = 0; c < n; c++) {
            let run = 1;
            for (let r = 1; r < n; r++) {
                if (grid[r][c] === grid[r - 1][c]) {
                    run++;
                    if (run === 5) score += 3;
                    else if (run > 5) score += 1;
                } else run = 1;
            }
        }

        for (let r = 0; r < n - 1; r++) {
            for (let c = 0; c < n - 1; c++) {
                const v = grid[r][c];
                if (v === grid[r][c + 1] && v === grid[r + 1][c] && v === grid[r + 1][c + 1]) score += 3;
            }
        }

        const matchFinder = (line) => {
            let hits = 0;
            for (let i = 0; i <= line.length - 11; i++) {
                const p1 = line[i]===1 && line[i+1]===0 && line[i+2]===1 && line[i+3]===1 && line[i+4]===1 && line[i+5]===0 && line[i+6]===1 && line[i+7]===0 && line[i+8]===0 && line[i+9]===0 && line[i+10]===0;
                const p2 = line[i]===0 && line[i+1]===0 && line[i+2]===0 && line[i+3]===0 && line[i+4]===1 && line[i+5]===0 && line[i+6]===1 && line[i+7]===1 && line[i+8]===1 && line[i+9]===0 && line[i+10]===1;
                if (p1 || p2) hits++;
            }
            return hits * 40;
        };
        for (let r = 0; r < n; r++) score += matchFinder(grid[r]);
        for (let c = 0; c < n; c++) {
            const col = new Array(n);
            for (let r = 0; r < n; r++) col[r] = grid[r][c];
            score += matchFinder(col);
        }

        let dark = 0;
        for (let r = 0; r < n; r++) for (let c = 0; c < n; c++) if (grid[r][c]) dark++;
        const pct = (dark * 100) / (n * n);
        const k = Math.floor(Math.abs(pct - 50) / 5);
        score += k * 10;
        return score;
    };

    const generateMatrix = (text) => {
        const bytes = new TextEncoder().encode(String(text || ''));
        let ver = 1;
        while (ver < VERSIONS.length && VERSIONS[ver].cap < bytes.length) ver++;
        if (ver >= VERSIONS.length) throw new Error('QR payload too long');

        const stream = encodeData(bytes, ver);
        const { size, mod, isFn } = buildMatrix(ver, stream);

        let bestGrid = null;
        let bestScore = Infinity;
        for (let m = 0; m < 8; m++) {
            const g = applyMaskAndFormat(size, mod, isFn, m);
            const s = penaltyScore(g);
            if (s < bestScore) {
                bestScore = s;
                bestGrid = g;
            }
        }
        return bestGrid;
    };

    const renderSvgElement = (text, pixelSize = 192) => {
        const grid = generateMatrix(text);
        const n = grid.length;
        const quiet = 3;
        const total = n + quiet * 2;
        let pathD = '';
        for (let r = 0; r < n; r++) {
            for (let c = 0; c < n; c++) {
                if (grid[r][c]) {
                    pathD += `M${c + quiet},${r + quiet}h1v1h-1z`;
                }
            }
        }
        const ns = 'http://www.w3.org/2000/svg';
        const svg = document.createElementNS(ns, 'svg');
        svg.setAttribute('viewBox', `0 0 ${total} ${total}`);
        svg.setAttribute('width', String(pixelSize));
        svg.setAttribute('height', String(pixelSize));
        svg.setAttribute('role', 'img');
        svg.setAttribute('aria-label', 'QR Code Akses Pintu Gym');
        svg.setAttribute('shape-rendering', 'crispEdges');

        const bg = document.createElementNS(ns, 'rect');
        bg.setAttribute('width', String(total));
        bg.setAttribute('height', String(total));
        bg.setAttribute('fill', '#ffffff');
        svg.appendChild(bg);

        const path = document.createElementNS(ns, 'path');
        path.setAttribute('d', pathD);
        path.setAttribute('fill', '#09090b');
        svg.appendChild(path);

        return svg;
    };

    return { generateMatrix, renderSvgElement };
})();
