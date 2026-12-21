# Third-party software

NewBedwars is licensed under the GNU General Public License v3.0 (`LICENSE.txt`, `META-INF/LICENSE.txt` in the jars).
The libraries below are shaded into the released jars and keep their own licenses.
Everything else (Paper, Velocity, Gson, SnakeYAML, PlaceholderAPI, WorldEdit, Citizens) is provided by the server and is not included.

| Jar | Library | License |
|---|---|---|
| `NewBedwars` | [ConfigUpdater](https://github.com/tchristofferson/Config-Updater) 2.2 (relocated to `com.l299l.newbedwars.libs.configupdater`) | MIT |
| `NewBedwars-Proxy` | [MySQL Connector/J](https://github.com/mysql/mysql-connector-j) 26.10.0 | GPL v2.0 with the Universal FOSS Exception v1.0 |

`NewBedwars-Panel` and `newbedwars-api` contain no third-party code.

## MySQL Connector/J

Copyright (c) 2000, 2026, Oracle and/or its affiliates.

Connector/J is included unmodified. It stays under the GNU General Public License v2.0. The
[Universal FOSS Exception, version 1.0](https://oss.oracle.com/licenses/universal-foss-exception) additionally permits
distributing it together with other free and open source software that comes with its complete source under an
OSI-approved or FSF-free license, without that software having to be licensed under the GPL v2.0. NewBedwars-Proxy is
such software (GPL v3.0).

The full license text, including the exception and the notices for the components inside Connector/J, is the file
`LICENSE` at the root of the proxy jar. The source code of this version is available at
<https://github.com/mysql/mysql-connector-j/tree/26.10.0> and <https://dev.mysql.com/downloads/connector/j/>.

## ConfigUpdater

```
MIT License

Copyright (c) 2023 tchristofferson

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```
