import json
import struct
import unittest
from check_imported_glb import validate

def make(**changes):
    doc = dict(asset={"version":"2.0"},buffers=[{"byteLength":36}],
               bufferViews=[{"buffer":0,"byteLength":36}],
               accessors=[{"bufferView":0,"componentType":5126,"type":"VEC3","count":3}],
               meshes=[{"primitives":[{"attributes":{"POSITION":0}}]}],
               nodes=[{"mesh":0}],scenes=[{"nodes":[0]}],scene=0)
    doc.update(changes)
    raw=json.dumps(doc).encode()
    raw+=b" "*(-len(raw)%4)
    return struct.pack("<4sII",b"glTF",2,12+8+len(raw)+8+36)+struct.pack("<II",len(raw),0x4E4F534A)+raw+struct.pack("<II",36,0x004E4942)+bytes(36)

class PreflightTest(unittest.TestCase):
    def test_valid_static_model(self):
        self.assertEqual(validate(make())["meshes"],1)

    def test_malformed_and_external_models(self):
        for data in (make()[:-1], make(buffers=[{"byteLength":36,"uri":"https://example.com/model.bin"}]),
                     make(accessors=[{"bufferView":0,"componentType":5126,"type":"VEC3","count":300}]),
                     make(nodes=[{"mesh":0,"children":[0]}]), make(extensionsUsed=["KHR_draco_mesh_compression"])):
            with self.subTest(data=data[:20]), self.assertRaises(ValueError):
                validate(data)

if __name__ == "__main__":
    unittest.main()
